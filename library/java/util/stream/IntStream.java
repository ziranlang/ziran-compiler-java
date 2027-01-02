package java.util.stream;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IntSummaryStatistics;
import java.util.Iterator;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.PrimitiveIterator;
import java.util.function.BiConsumer;
import java.util.function.IntBinaryOperator;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntPredicate;
import java.util.function.IntSupplier;
import java.util.function.IntToDoubleFunction;
import java.util.function.IntToLongFunction;
import java.util.function.IntUnaryOperator;
import java.util.function.ObjIntConsumer;
import java.util.function.Supplier;

/** A chain of steps over numbers of the type int. */
public class IntStream implements BaseStream<Integer, IntStream> {
  private final Iterator<Integer> source;
  private boolean linked;
  /** How many values the source has, or -1 if it does not know. */
  long size = -1;
  /** Whether each value of the source is larger than the one before. */
  boolean rises;
  private Runnable closing;

  IntStream(Iterator<Integer> source, Runnable closing) {
    this.source = source;
    this.closing = closing;
  }

  /** The values for the next step. A stream takes only one. */
  private Iterator<Integer> take() {
    if (linked) throw new IllegalStateException("stream has already been operated upon or closed");
    linked = true;
    return source;
  }

  /** The stream of values that a class of the JDK gives. */
  public static IntStream over(Iterable<Integer> values) {
    return new IntStream(values.iterator(), null);
  }

  public static IntStream empty() {
    return new IntStream(new Ahead<Integer>() {
      boolean advance() {
        return false;
      }
    }, null);
  }

  public static IntStream.Builder builder() {
    return new IntStream.Builder();
  }

  /** Collects the values of a stream one by one. */
  public static class Builder implements IntConsumer {
    private final ArrayList<Integer> values = new ArrayList<Integer>();

    public void accept(int value) {
      values.add(value);
    }

    public IntStream.Builder add(int value) {
      values.add(value);
      return this;
    }

    public IntStream build() {
      return new IntStream(values.iterator(), null);
    }
  }

  /** Gives any number of values for one. */
  public interface IntMapMultiConsumer {
    void accept(int value, IntConsumer sink);
  }

  public IntStream mapMulti(IntStream.IntMapMultiConsumer change) {
    return flatMap(value -> {
      IntStream.Builder out = IntStream.builder();
      change.accept(value, out);
      return out.build();
    });
  }

  public static IntStream of(int... values) {
    IntStream all = new IntStream(new Ahead<Integer>() {
      private int at;

      boolean advance() {
        if (at >= values.length) return false;
        value = values[at++];
        return true;
      }
    }, null);
    all.size = values.length;
    return all;
  }

  public static IntStream iterate(int seed, IntUnaryOperator next) {
    return iterate(seed, value -> true, next);
  }

  public static IntStream iterate(int seed, IntPredicate more, IntUnaryOperator next) {
    return new IntStream(new Ahead<Integer>() {
      private boolean started;
      private int last = seed;

      boolean advance() {
        if (started) last = next.applyAsInt(last);
        started = true;
        value = last;
        return more.test(last);
      }
    }, null);
  }

  public static IntStream generate(IntSupplier values) {
    return new IntStream(new Ahead<Integer>() {
      boolean advance() {
        value = values.getAsInt();
        return true;
      }
    }, null);
  }

  public static IntStream concat(IntStream first, IntStream second) {
    Iterator<Integer> head = first.take();
    Iterator<Integer> tail = second.take();
    return new IntStream(new Ahead<Integer>() {
      boolean advance() {
        Iterator<Integer> from = head.hasNext() ? head : tail;
        if (!from.hasNext()) return false;
        value = from.next();
        return true;
      }
    }, () -> {
      first.close();
      second.close();
    });
  }

  public static IntStream range(int from, int to) {
    IntStream all = new IntStream(new Ahead<Integer>() {
      private int at = from;

      boolean advance() {
        if (at >= to) return false;
        value = at++;
        return true;
      }
    }, null);
    all.size = Math.max(0, to - from);
    all.rises = true;
    return all;
  }

  public static IntStream rangeClosed(int from, int to) {
    return from > to ? IntStream.empty() : concat(range(from, to), of(to));
  }

  public IntStream filter(IntPredicate test) {
    Iterator<Integer> from = take();
    return new IntStream(new Ahead<Integer>() {
      boolean advance() {
        while (from.hasNext()) {
          value = from.next();
          if (test.test(value)) return true;
        }
        return false;
      }
    }, closing);
  }

  public IntStream map(IntUnaryOperator change) {
    Iterator<Integer> from = take();
    return new IntStream(new Ahead<Integer>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = change.applyAsInt(from.next());
        return true;
      }
    }, closing);
  }

  public <R> Stream<R> mapToObj(IntFunction<R> change) {
    Iterator<Integer> from = take();
    return new Stream<R>(new Ahead<R>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = change.apply(from.next());
        return true;
      }
    }, closing);
  }

  public LongStream mapToLong(IntToLongFunction change) {
    Iterator<Integer> from = take();
    return new LongStream(new Ahead<Long>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = change.applyAsLong(from.next());
        return true;
      }
    }, closing);
  }

  public DoubleStream mapToDouble(IntToDoubleFunction change) {
    Iterator<Integer> from = take();
    return new DoubleStream(new Ahead<Double>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = change.applyAsDouble(from.next());
        return true;
      }
    }, closing);
  }

  public LongStream asLongStream() {
    return mapToLong(value -> value);
  }

  public DoubleStream asDoubleStream() {
    return mapToDouble(value -> value);
  }

  public Stream<Integer> boxed() {
    return new Stream<Integer>(take(), closing);
  }

  public IntStream flatMap(IntFunction<IntStream> change) {
    Iterator<Integer> from = take();
    return new IntStream(new Ahead<Integer>() {
      private IntStream part;
      private Iterator<Integer> inner;

      boolean advance() {
        while (true) {
          if (inner != null && inner.hasNext()) {
            value = inner.next();
            return true;
          }
          if (part != null) part.close();
          if (!from.hasNext()) return false;
          part = change.apply(from.next());
          inner = part == null ? null : part.iterator();
        }
      }
    }, closing);
  }

  public IntStream distinct() {
    HashSet<Integer> seen = new HashSet<Integer>();
    return filter(value -> seen.add(value));
  }

  public IntStream sorted() {
    Iterator<Integer> from = take();
    return new IntStream(new Ahead<Integer>() {
      private Iterator<Integer> ordered;

      boolean advance() {
        if (ordered == null) {
          ArrayList<Integer> all = new ArrayList<Integer>();
          while (from.hasNext()) all.add(from.next());
          all.sort(null);
          ordered = all.iterator();
        }
        if (!ordered.hasNext()) return false;
        value = ordered.next();
        return true;
      }
    }, closing);
  }

  public IntStream peek(IntConsumer action) {
    Iterator<Integer> from = take();
    return new IntStream(new Ahead<Integer>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = from.next();
        action.accept(value);
        return true;
      }
    }, closing);
  }

  public IntStream limit(long count) {
    if (count < 0) throw new IllegalArgumentException(String.valueOf(count));
    Iterator<Integer> from = take();
    return new IntStream(new Ahead<Integer>() {
      private long left = count;

      boolean advance() {
        if (left <= 0 || !from.hasNext()) return false;
        left--;
        value = from.next();
        return true;
      }
    }, closing);
  }

  public IntStream skip(long count) {
    if (count < 0) throw new IllegalArgumentException(String.valueOf(count));
    Iterator<Integer> from = take();
    return new IntStream(new Ahead<Integer>() {
      private long left = count;

      boolean advance() {
        for (; left > 0 && from.hasNext(); left--) from.next();
        if (!from.hasNext()) return false;
        value = from.next();
        return true;
      }
    }, closing);
  }

  public IntStream takeWhile(IntPredicate test) {
    Iterator<Integer> from = take();
    return new IntStream(new Ahead<Integer>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = from.next();
        return test.test(value);
      }
    }, closing);
  }

  public IntStream dropWhile(IntPredicate test) {
    Iterator<Integer> from = take();
    return new IntStream(new Ahead<Integer>() {
      private boolean passed;

      boolean advance() {
        while (from.hasNext()) {
          value = from.next();
          if (passed || !test.test(value)) {
            passed = true;
            return true;
          }
        }
        return false;
      }
    }, closing);
  }

  public void forEach(IntConsumer action) {
    Iterator<Integer> from = take();
    while (from.hasNext()) action.accept(from.next());
  }

  public void forEachOrdered(IntConsumer action) {
    forEach(action);
  }

  public int[] toArray() {
    ArrayList<Integer> all = new ArrayList<Integer>();
    forEach(value -> all.add(value));
    int[] out = new int[all.size()];
    for (int i = 0; i < out.length; i++) out[i] = all.get(i);
    return out;
  }

  public int reduce(int start, IntBinaryOperator join) {
    Iterator<Integer> from = take();
    int sum = start;
    while (from.hasNext()) sum = join.applyAsInt(sum, from.next());
    return sum;
  }

  public OptionalInt reduce(IntBinaryOperator join) {
    Iterator<Integer> from = take();
    if (!from.hasNext()) return OptionalInt.empty();
    int sum = from.next();
    while (from.hasNext()) sum = join.applyAsInt(sum, from.next());
    return OptionalInt.of(sum);
  }

  public <R> R collect(Supplier<R> create, ObjIntConsumer<R> add, BiConsumer<R, R> combine) {
    R parts = create.get();
    forEach(value -> add.accept(parts, value));
    return parts;
  }

  public OptionalInt min() {
    return reduce((a, b) -> Math.min(a, b));
  }

  public OptionalInt max() {
    return reduce((a, b) -> Math.max(a, b));
  }

  public IntSummaryStatistics summaryStatistics() {
    IntSummaryStatistics all = new IntSummaryStatistics();
    forEach(value -> all.accept(value));
    return all;
  }

  public int sum() {
    return reduce(0, (a, b) -> a + b);
  }

  public OptionalDouble average() {
    IntSummaryStatistics all = summaryStatistics();
    return all.getCount() == 0 ? OptionalDouble.empty() : OptionalDouble.of(all.getAverage());
  }

  public long count() {
    Iterator<Integer> from = take();
    long count = 0;
    for (; from.hasNext(); count++) from.next();
    return count;
  }

  public boolean anyMatch(IntPredicate test) {
    Iterator<Integer> from = take();
    while (from.hasNext()) {
      if (test.test(from.next())) return true;
    }
    return false;
  }

  public boolean allMatch(IntPredicate test) {
    return !anyMatch(value -> !test.test(value));
  }

  public boolean noneMatch(IntPredicate test) {
    return !anyMatch(test);
  }

  public OptionalInt findFirst() {
    Iterator<Integer> from = take();
    return from.hasNext() ? OptionalInt.of(from.next()) : OptionalInt.empty();
  }

  public OptionalInt findAny() {
    return findFirst();
  }

  public PrimitiveIterator.OfInt iterator() {
    return new IntCursor(take());
  }

  public boolean isParallel() {
    return false;
  }

  public IntStream sequential() {
    return this;
  }

  public IntStream parallel() {
    return this;
  }

  public IntStream unordered() {
    return this;
  }

  public IntStream onClose(Runnable action) {
    Runnable before = closing;
    return new IntStream(take(), () -> {
      if (before != null) before.run();
      action.run();
    });
  }

  public void close() {
    linked = true;
    Runnable action = closing;
    closing = null;
    if (action != null) action.run();
  }
}
