package java.util.stream;

import java.util.ArrayList;
import java.util.DoubleSummaryStatistics;
import java.util.HashSet;
import java.util.Iterator;
import java.util.OptionalDouble;
import java.util.PrimitiveIterator;
import java.util.function.BiConsumer;
import java.util.function.DoubleBinaryOperator;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoublePredicate;
import java.util.function.DoubleSupplier;
import java.util.function.DoubleToIntFunction;
import java.util.function.DoubleToLongFunction;
import java.util.function.DoubleUnaryOperator;
import java.util.function.ObjDoubleConsumer;
import java.util.function.Supplier;

/** A chain of steps over numbers of the type double. */
public class DoubleStream implements BaseStream<Double, DoubleStream> {
  private final Iterator<Double> source;
  private boolean linked;
  /** How many values the source has, or -1 if it does not know. */
  long size = -1;
  private Runnable closing;

  DoubleStream(Iterator<Double> source, Runnable closing) {
    this.source = source;
    this.closing = closing;
  }

  /** The values for the next step. A stream takes only one. */
  private Iterator<Double> take() {
    if (linked) throw new IllegalStateException("stream has already been operated upon or closed");
    linked = true;
    return source;
  }

  /** The stream of values that a class of the JDK gives. */
  public static DoubleStream over(Iterable<Double> values) {
    return new DoubleStream(values.iterator(), null);
  }

  public static DoubleStream empty() {
    return new DoubleStream(new Ahead<Double>() {
      boolean advance() {
        return false;
      }
    }, null);
  }

  public static DoubleStream.Builder builder() {
    return new DoubleStream.Builder();
  }

  /** Collects the values of a stream one by one. */
  public static class Builder implements DoubleConsumer {
    private final ArrayList<Double> values = new ArrayList<Double>();

    public void accept(double value) {
      values.add(value);
    }

    public DoubleStream.Builder add(double value) {
      values.add(value);
      return this;
    }

    public DoubleStream build() {
      return new DoubleStream(values.iterator(), null);
    }
  }

  /** Gives any number of values for one. */
  public interface DoubleMapMultiConsumer {
    void accept(double value, DoubleConsumer sink);
  }

  public DoubleStream mapMulti(DoubleStream.DoubleMapMultiConsumer change) {
    return flatMap(value -> {
      DoubleStream.Builder out = DoubleStream.builder();
      change.accept(value, out);
      return out.build();
    });
  }

  public static DoubleStream of(double... values) {
    DoubleStream all = new DoubleStream(new Ahead<Double>() {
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

  public static DoubleStream iterate(double seed, DoubleUnaryOperator next) {
    return iterate(seed, value -> true, next);
  }

  public static DoubleStream iterate(double seed, DoublePredicate more, DoubleUnaryOperator next) {
    return new DoubleStream(new Ahead<Double>() {
      private boolean started;
      private double last = seed;

      boolean advance() {
        if (started) last = next.applyAsDouble(last);
        started = true;
        value = last;
        return more.test(last);
      }
    }, null);
  }

  public static DoubleStream generate(DoubleSupplier values) {
    return new DoubleStream(new Ahead<Double>() {
      boolean advance() {
        value = values.getAsDouble();
        return true;
      }
    }, null);
  }

  public static DoubleStream concat(DoubleStream first, DoubleStream second) {
    Iterator<Double> head = first.take();
    Iterator<Double> tail = second.take();
    return new DoubleStream(new Ahead<Double>() {
      boolean advance() {
        Iterator<Double> from = head.hasNext() ? head : tail;
        if (!from.hasNext()) return false;
        value = from.next();
        return true;
      }
    }, () -> {
      first.close();
      second.close();
    });
  }

  public DoubleStream filter(DoublePredicate test) {
    Iterator<Double> from = take();
    return new DoubleStream(new Ahead<Double>() {
      boolean advance() {
        while (from.hasNext()) {
          value = from.next();
          if (test.test(value)) return true;
        }
        return false;
      }
    }, closing);
  }

  public DoubleStream map(DoubleUnaryOperator change) {
    Iterator<Double> from = take();
    return new DoubleStream(new Ahead<Double>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = change.applyAsDouble(from.next());
        return true;
      }
    }, closing);
  }

  public <R> Stream<R> mapToObj(DoubleFunction<R> change) {
    Iterator<Double> from = take();
    return new Stream<R>(new Ahead<R>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = change.apply(from.next());
        return true;
      }
    }, closing);
  }

  public IntStream mapToInt(DoubleToIntFunction change) {
    Iterator<Double> from = take();
    return new IntStream(new Ahead<Integer>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = change.applyAsInt(from.next());
        return true;
      }
    }, closing);
  }

  public LongStream mapToLong(DoubleToLongFunction change) {
    Iterator<Double> from = take();
    return new LongStream(new Ahead<Long>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = change.applyAsLong(from.next());
        return true;
      }
    }, closing);
  }

  public Stream<Double> boxed() {
    return new Stream<Double>(take(), closing);
  }

  public DoubleStream flatMap(DoubleFunction<DoubleStream> change) {
    Iterator<Double> from = take();
    return new DoubleStream(new Ahead<Double>() {
      private DoubleStream part;
      private Iterator<Double> inner;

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

  public DoubleStream distinct() {
    HashSet<Double> seen = new HashSet<Double>();
    return filter(value -> seen.add(value));
  }

  public DoubleStream sorted() {
    Iterator<Double> from = take();
    return new DoubleStream(new Ahead<Double>() {
      private Iterator<Double> ordered;

      boolean advance() {
        if (ordered == null) {
          ArrayList<Double> all = new ArrayList<Double>();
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

  public DoubleStream peek(DoubleConsumer action) {
    Iterator<Double> from = take();
    return new DoubleStream(new Ahead<Double>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = from.next();
        action.accept(value);
        return true;
      }
    }, closing);
  }

  public DoubleStream limit(long count) {
    if (count < 0) throw new IllegalArgumentException(String.valueOf(count));
    Iterator<Double> from = take();
    return new DoubleStream(new Ahead<Double>() {
      private long left = count;

      boolean advance() {
        if (left <= 0 || !from.hasNext()) return false;
        left--;
        value = from.next();
        return true;
      }
    }, closing);
  }

  public DoubleStream skip(long count) {
    if (count < 0) throw new IllegalArgumentException(String.valueOf(count));
    Iterator<Double> from = take();
    return new DoubleStream(new Ahead<Double>() {
      private long left = count;

      boolean advance() {
        for (; left > 0 && from.hasNext(); left--) from.next();
        if (!from.hasNext()) return false;
        value = from.next();
        return true;
      }
    }, closing);
  }

  public DoubleStream takeWhile(DoublePredicate test) {
    Iterator<Double> from = take();
    return new DoubleStream(new Ahead<Double>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = from.next();
        return test.test(value);
      }
    }, closing);
  }

  public DoubleStream dropWhile(DoublePredicate test) {
    Iterator<Double> from = take();
    return new DoubleStream(new Ahead<Double>() {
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

  public void forEach(DoubleConsumer action) {
    Iterator<Double> from = take();
    while (from.hasNext()) action.accept(from.next());
  }

  public void forEachOrdered(DoubleConsumer action) {
    forEach(action);
  }

  public double[] toArray() {
    ArrayList<Double> all = new ArrayList<Double>();
    forEach(value -> all.add(value));
    double[] out = new double[all.size()];
    for (int i = 0; i < out.length; i++) out[i] = all.get(i);
    return out;
  }

  public double reduce(double start, DoubleBinaryOperator join) {
    Iterator<Double> from = take();
    double sum = start;
    while (from.hasNext()) sum = join.applyAsDouble(sum, from.next());
    return sum;
  }

  public OptionalDouble reduce(DoubleBinaryOperator join) {
    Iterator<Double> from = take();
    if (!from.hasNext()) return OptionalDouble.empty();
    double sum = from.next();
    while (from.hasNext()) sum = join.applyAsDouble(sum, from.next());
    return OptionalDouble.of(sum);
  }

  public <R> R collect(Supplier<R> create, ObjDoubleConsumer<R> add, BiConsumer<R, R> combine) {
    R parts = create.get();
    forEach(value -> add.accept(parts, value));
    return parts;
  }

  public OptionalDouble min() {
    return reduce((a, b) -> Math.min(a, b));
  }

  public OptionalDouble max() {
    return reduce((a, b) -> Math.max(a, b));
  }

  public DoubleSummaryStatistics summaryStatistics() {
    DoubleSummaryStatistics all = new DoubleSummaryStatistics();
    forEach(value -> all.accept(value));
    return all;
  }

  public double sum() {
    return summaryStatistics().getSum();
  }

  public OptionalDouble average() {
    DoubleSummaryStatistics all = summaryStatistics();
    return all.getCount() == 0 ? OptionalDouble.empty() : OptionalDouble.of(all.getAverage());
  }

  public long count() {
    Iterator<Double> from = take();
    long count = 0;
    for (; from.hasNext(); count++) from.next();
    return count;
  }

  public boolean anyMatch(DoublePredicate test) {
    Iterator<Double> from = take();
    while (from.hasNext()) {
      if (test.test(from.next())) return true;
    }
    return false;
  }

  public boolean allMatch(DoublePredicate test) {
    return !anyMatch(value -> !test.test(value));
  }

  public boolean noneMatch(DoublePredicate test) {
    return !anyMatch(test);
  }

  public OptionalDouble findFirst() {
    Iterator<Double> from = take();
    return from.hasNext() ? OptionalDouble.of(from.next()) : OptionalDouble.empty();
  }

  public OptionalDouble findAny() {
    return findFirst();
  }

  public PrimitiveIterator.OfDouble iterator() {
    return new DoubleCursor(take());
  }

  public boolean isParallel() {
    return false;
  }

  public DoubleStream sequential() {
    return this;
  }

  public DoubleStream parallel() {
    return this;
  }

  public DoubleStream unordered() {
    return this;
  }

  public DoubleStream onClose(Runnable action) {
    Runnable before = closing;
    return new DoubleStream(take(), () -> {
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
