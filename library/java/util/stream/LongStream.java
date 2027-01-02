package java.util.stream;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LongSummaryStatistics;
import java.util.OptionalDouble;
import java.util.OptionalLong;
import java.util.PrimitiveIterator;
import java.util.function.BiConsumer;
import java.util.function.LongBinaryOperator;
import java.util.function.LongConsumer;
import java.util.function.LongFunction;
import java.util.function.LongPredicate;
import java.util.function.LongSupplier;
import java.util.function.LongToDoubleFunction;
import java.util.function.LongToIntFunction;
import java.util.function.LongUnaryOperator;
import java.util.function.ObjLongConsumer;
import java.util.function.Supplier;

/** A chain of steps over numbers of the type long. */
public class LongStream implements BaseStream<Long, LongStream> {
  private final Iterator<Long> source;
  private boolean linked;
  /** How many values the source has, or -1 if it does not know. */
  long size = -1;
  /** Whether each value of the source is larger than the one before. */
  boolean rises;
  private Runnable closing;

  LongStream(Iterator<Long> source, Runnable closing) {
    this.source = source;
    this.closing = closing;
  }

  /** The values for the next step. A stream takes only one. */
  private Iterator<Long> take() {
    if (linked) throw new IllegalStateException("stream has already been operated upon or closed");
    linked = true;
    return source;
  }

  /** The stream of values that a class of the JDK gives. */
  public static LongStream over(Iterable<Long> values) {
    return new LongStream(values.iterator(), null);
  }

  public static LongStream empty() {
    return new LongStream(new Ahead<Long>() {
      boolean advance() {
        return false;
      }
    }, null);
  }

  public static LongStream.Builder builder() {
    return new LongStream.Builder();
  }

  /** Collects the values of a stream one by one. */
  public static class Builder implements LongConsumer {
    private final ArrayList<Long> values = new ArrayList<Long>();

    public void accept(long value) {
      values.add(value);
    }

    public LongStream.Builder add(long value) {
      values.add(value);
      return this;
    }

    public LongStream build() {
      return new LongStream(values.iterator(), null);
    }
  }

  /** Gives any number of values for one. */
  public interface LongMapMultiConsumer {
    void accept(long value, LongConsumer sink);
  }

  public LongStream mapMulti(LongStream.LongMapMultiConsumer change) {
    return flatMap(value -> {
      LongStream.Builder out = LongStream.builder();
      change.accept(value, out);
      return out.build();
    });
  }

  public static LongStream of(long... values) {
    LongStream all = new LongStream(new Ahead<Long>() {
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

  public static LongStream iterate(long seed, LongUnaryOperator next) {
    return iterate(seed, value -> true, next);
  }

  public static LongStream iterate(long seed, LongPredicate more, LongUnaryOperator next) {
    return new LongStream(new Ahead<Long>() {
      private boolean started;
      private long last = seed;

      boolean advance() {
        if (started) last = next.applyAsLong(last);
        started = true;
        value = last;
        return more.test(last);
      }
    }, null);
  }

  public static LongStream generate(LongSupplier values) {
    return new LongStream(new Ahead<Long>() {
      boolean advance() {
        value = values.getAsLong();
        return true;
      }
    }, null);
  }

  public static LongStream concat(LongStream first, LongStream second) {
    Iterator<Long> head = first.take();
    Iterator<Long> tail = second.take();
    return new LongStream(new Ahead<Long>() {
      boolean advance() {
        Iterator<Long> from = head.hasNext() ? head : tail;
        if (!from.hasNext()) return false;
        value = from.next();
        return true;
      }
    }, () -> {
      first.close();
      second.close();
    });
  }

  public static LongStream range(long from, long to) {
    LongStream all = new LongStream(new Ahead<Long>() {
      private long at = from;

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

  public static LongStream rangeClosed(long from, long to) {
    return from > to ? LongStream.empty() : concat(range(from, to), of(to));
  }

  public LongStream filter(LongPredicate test) {
    Iterator<Long> from = take();
    return new LongStream(new Ahead<Long>() {
      boolean advance() {
        while (from.hasNext()) {
          value = from.next();
          if (test.test(value)) return true;
        }
        return false;
      }
    }, closing);
  }

  public LongStream map(LongUnaryOperator change) {
    Iterator<Long> from = take();
    return new LongStream(new Ahead<Long>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = change.applyAsLong(from.next());
        return true;
      }
    }, closing);
  }

  public <R> Stream<R> mapToObj(LongFunction<R> change) {
    Iterator<Long> from = take();
    return new Stream<R>(new Ahead<R>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = change.apply(from.next());
        return true;
      }
    }, closing);
  }

  public IntStream mapToInt(LongToIntFunction change) {
    Iterator<Long> from = take();
    return new IntStream(new Ahead<Integer>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = change.applyAsInt(from.next());
        return true;
      }
    }, closing);
  }

  public DoubleStream mapToDouble(LongToDoubleFunction change) {
    Iterator<Long> from = take();
    return new DoubleStream(new Ahead<Double>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = change.applyAsDouble(from.next());
        return true;
      }
    }, closing);
  }

  public DoubleStream asDoubleStream() {
    return mapToDouble(value -> value);
  }

  public Stream<Long> boxed() {
    return new Stream<Long>(take(), closing);
  }

  public LongStream flatMap(LongFunction<LongStream> change) {
    Iterator<Long> from = take();
    return new LongStream(new Ahead<Long>() {
      private LongStream part;
      private Iterator<Long> inner;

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

  public LongStream distinct() {
    HashSet<Long> seen = new HashSet<Long>();
    return filter(value -> seen.add(value));
  }

  public LongStream sorted() {
    Iterator<Long> from = take();
    return new LongStream(new Ahead<Long>() {
      private Iterator<Long> ordered;

      boolean advance() {
        if (ordered == null) {
          ArrayList<Long> all = new ArrayList<Long>();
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

  public LongStream peek(LongConsumer action) {
    Iterator<Long> from = take();
    return new LongStream(new Ahead<Long>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = from.next();
        action.accept(value);
        return true;
      }
    }, closing);
  }

  public LongStream limit(long count) {
    if (count < 0) throw new IllegalArgumentException(String.valueOf(count));
    Iterator<Long> from = take();
    return new LongStream(new Ahead<Long>() {
      private long left = count;

      boolean advance() {
        if (left <= 0 || !from.hasNext()) return false;
        left--;
        value = from.next();
        return true;
      }
    }, closing);
  }

  public LongStream skip(long count) {
    if (count < 0) throw new IllegalArgumentException(String.valueOf(count));
    Iterator<Long> from = take();
    return new LongStream(new Ahead<Long>() {
      private long left = count;

      boolean advance() {
        for (; left > 0 && from.hasNext(); left--) from.next();
        if (!from.hasNext()) return false;
        value = from.next();
        return true;
      }
    }, closing);
  }

  public LongStream takeWhile(LongPredicate test) {
    Iterator<Long> from = take();
    return new LongStream(new Ahead<Long>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = from.next();
        return test.test(value);
      }
    }, closing);
  }

  public LongStream dropWhile(LongPredicate test) {
    Iterator<Long> from = take();
    return new LongStream(new Ahead<Long>() {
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

  public void forEach(LongConsumer action) {
    Iterator<Long> from = take();
    while (from.hasNext()) action.accept(from.next());
  }

  public void forEachOrdered(LongConsumer action) {
    forEach(action);
  }

  public long[] toArray() {
    ArrayList<Long> all = new ArrayList<Long>();
    forEach(value -> all.add(value));
    long[] out = new long[all.size()];
    for (int i = 0; i < out.length; i++) out[i] = all.get(i);
    return out;
  }

  public long reduce(long start, LongBinaryOperator join) {
    Iterator<Long> from = take();
    long sum = start;
    while (from.hasNext()) sum = join.applyAsLong(sum, from.next());
    return sum;
  }

  public OptionalLong reduce(LongBinaryOperator join) {
    Iterator<Long> from = take();
    if (!from.hasNext()) return OptionalLong.empty();
    long sum = from.next();
    while (from.hasNext()) sum = join.applyAsLong(sum, from.next());
    return OptionalLong.of(sum);
  }

  public <R> R collect(Supplier<R> create, ObjLongConsumer<R> add, BiConsumer<R, R> combine) {
    R parts = create.get();
    forEach(value -> add.accept(parts, value));
    return parts;
  }

  public OptionalLong min() {
    return reduce((a, b) -> Math.min(a, b));
  }

  public OptionalLong max() {
    return reduce((a, b) -> Math.max(a, b));
  }

  public LongSummaryStatistics summaryStatistics() {
    LongSummaryStatistics all = new LongSummaryStatistics();
    forEach(value -> all.accept(value));
    return all;
  }

  public long sum() {
    return reduce(0, (a, b) -> a + b);
  }

  public OptionalDouble average() {
    LongSummaryStatistics all = summaryStatistics();
    return all.getCount() == 0 ? OptionalDouble.empty() : OptionalDouble.of(all.getAverage());
  }

  public long count() {
    Iterator<Long> from = take();
    long count = 0;
    for (; from.hasNext(); count++) from.next();
    return count;
  }

  public boolean anyMatch(LongPredicate test) {
    Iterator<Long> from = take();
    while (from.hasNext()) {
      if (test.test(from.next())) return true;
    }
    return false;
  }

  public boolean allMatch(LongPredicate test) {
    return !anyMatch(value -> !test.test(value));
  }

  public boolean noneMatch(LongPredicate test) {
    return !anyMatch(test);
  }

  public OptionalLong findFirst() {
    Iterator<Long> from = take();
    return from.hasNext() ? OptionalLong.of(from.next()) : OptionalLong.empty();
  }

  public OptionalLong findAny() {
    return findFirst();
  }

  public PrimitiveIterator.OfLong iterator() {
    return new LongCursor(take());
  }

  public boolean isParallel() {
    return false;
  }

  public LongStream sequential() {
    return this;
  }

  public LongStream parallel() {
    return this;
  }

  public LongStream unordered() {
    return this;
  }

  public LongStream onClose(Runnable action) {
    Runnable before = closing;
    return new LongStream(take(), () -> {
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
