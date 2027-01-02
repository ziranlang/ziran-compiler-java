package java.util.stream;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BinaryOperator;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.LongConsumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;
import java.util.function.ToLongFunction;
import java.util.function.UnaryOperator;

/** A chain of steps over values. Each value passes all steps before the next one starts. */
public class Stream<T> implements BaseStream<T, Stream<T>> {
  private final Iterator<T> source;
  private boolean linked;
  /** How many values the source has, or -1 if it does not know. */
  long size = -1;
  /** The collection whose values this has, or null. */
  Collection<T> origin;
  private Runnable closing;

  Stream(Iterator<T> source, Runnable closing) {
    this.source = source;
    this.closing = closing;
  }

  /** The values for the next step. A stream takes only one. */
  private Iterator<T> take() {
    if (linked) throw new IllegalStateException("stream has already been operated upon or closed");
    linked = true;
    return source;
  }

  /** The stream of a collection, which the compiler calls for `stream()`. */
  public static <T> Stream<T> over(Iterable<T> values) {
    Stream<T> all = new Stream<T>(values.iterator(), null);
    if (values instanceof Collection) all.origin = (Collection<T>) values;
    return all;
  }

  public static <T> Stream<T> empty() {
    return new Stream<T>(new Ahead<T>() {
      boolean advance() {
        return false;
      }
    }, null);
  }

  public static <T> Stream<T> of(T... values) {
    Stream<T> all = new Stream<T>(new Ahead<T>() {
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

  public static <T> Stream<T> ofNullable(T value) {
    return value == null ? Stream.empty() : Stream.of(value);
  }

  public static <T> Stream<T> iterate(T seed, UnaryOperator<T> next) {
    return iterate(seed, value -> true, next);
  }

  public static <T> Stream<T> iterate(T seed, Predicate<T> more, UnaryOperator<T> next) {
    return new Stream<T>(new Ahead<T>() {
      private boolean started;
      private T last = seed;

      boolean advance() {
        if (started) last = next.apply(last);
        started = true;
        value = last;
        return more.test(last);
      }
    }, null);
  }

  public static <T> Stream<T> generate(Supplier<T> values) {
    return new Stream<T>(new Ahead<T>() {
      boolean advance() {
        value = values.get();
        return true;
      }
    }, null);
  }

  public static <T> Stream<T> concat(Stream<T> first, Stream<T> second) {
    Iterator<T> head = first.take();
    Iterator<T> tail = second.take();
    return new Stream<T>(new Ahead<T>() {
      boolean advance() {
        Iterator<T> from = head.hasNext() ? head : tail;
        if (!from.hasNext()) return false;
        value = from.next();
        return true;
      }
    }, () -> {
      first.close();
      second.close();
    });
  }

  public static <T> Stream.Builder<T> builder() {
    return new Stream.Builder<T>();
  }

  /** Collects the values of a stream one by one. */
  public static class Builder<T> implements Consumer<T> {
    private final ArrayList<T> values = new ArrayList<T>();

    public void accept(T value) {
      values.add(value);
    }

    public Stream.Builder<T> add(T value) {
      values.add(value);
      return this;
    }

    public Stream<T> build() {
      return Stream.over(values);
    }
  }

  public Stream<T> filter(Predicate<T> test) {
    Iterator<T> from = take();
    return new Stream<T>(new Ahead<T>() {
      boolean advance() {
        while (from.hasNext()) {
          value = from.next();
          if (test.test(value)) return true;
        }
        return false;
      }
    }, closing);
  }

  public <R> Stream<R> map(Function<T, R> change) {
    Iterator<T> from = take();
    return new Stream<R>(new Ahead<R>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = change.apply(from.next());
        return true;
      }
    }, closing);
  }

  public IntStream mapToInt(ToIntFunction<T> change) {
    Iterator<T> from = take();
    return new IntStream(new Ahead<Integer>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = change.applyAsInt(from.next());
        return true;
      }
    }, closing);
  }

  public LongStream mapToLong(ToLongFunction<T> change) {
    Iterator<T> from = take();
    return new LongStream(new Ahead<Long>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = change.applyAsLong(from.next());
        return true;
      }
    }, closing);
  }

  public DoubleStream mapToDouble(ToDoubleFunction<T> change) {
    Iterator<T> from = take();
    return new DoubleStream(new Ahead<Double>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = change.applyAsDouble(from.next());
        return true;
      }
    }, closing);
  }

  public <R> Stream<R> flatMap(Function<T, Stream<R>> change) {
    Iterator<T> from = take();
    return new Stream<R>(new Ahead<R>() {
      private Stream<R> part;
      private Iterator<R> inner;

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

  public IntStream flatMapToInt(Function<T, IntStream> change) {
    Iterator<T> from = take();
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

  public LongStream flatMapToLong(Function<T, LongStream> change) {
    Iterator<T> from = take();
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

  public DoubleStream flatMapToDouble(Function<T, DoubleStream> change) {
    Iterator<T> from = take();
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

  public <R> Stream<R> mapMulti(BiConsumer<T, Consumer<R>> change) {
    return flatMap(value -> {
      ArrayList<R> out = new ArrayList<R>();
      Consumer<R> sink = item -> out.add(item);
      change.accept(value, sink);
      return Stream.over(out);
    });
  }

  public IntStream mapMultiToInt(BiConsumer<T, IntConsumer> change) {
    return flatMapToInt(value -> {
      IntStream.Builder out = IntStream.builder();
      change.accept(value, out);
      return out.build();
    });
  }

  public LongStream mapMultiToLong(BiConsumer<T, LongConsumer> change) {
    return flatMapToLong(value -> {
      LongStream.Builder out = LongStream.builder();
      change.accept(value, out);
      return out.build();
    });
  }

  public DoubleStream mapMultiToDouble(BiConsumer<T, DoubleConsumer> change) {
    return flatMapToDouble(value -> {
      DoubleStream.Builder out = DoubleStream.builder();
      change.accept(value, out);
      return out.build();
    });
  }

  public Stream<T> distinct() {
    HashSet<T> seen = new HashSet<T>();
    return filter(value -> seen.add(value));
  }

  public Stream<T> sorted() {
    Iterator<T> from = take();
    return new Stream<T>(new Ahead<T>() {
      private Iterator<T> ordered;

      boolean advance() {
        if (ordered == null) {
          ArrayList<T> all = new ArrayList<T>();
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

  public Stream<T> sorted(Comparator<T> order) {
    Iterator<T> from = take();
    return new Stream<T>(new Ahead<T>() {
      private Iterator<T> ordered;

      boolean advance() {
        if (ordered == null) {
          ArrayList<T> all = new ArrayList<T>();
          while (from.hasNext()) all.add(from.next());
          all.sort(order);
          ordered = all.iterator();
        }
        if (!ordered.hasNext()) return false;
        value = ordered.next();
        return true;
      }
    }, closing);
  }

  public Stream<T> peek(Consumer<T> action) {
    Iterator<T> from = take();
    return new Stream<T>(new Ahead<T>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = from.next();
        action.accept(value);
        return true;
      }
    }, closing);
  }

  public Stream<T> limit(long count) {
    if (count < 0) throw new IllegalArgumentException(String.valueOf(count));
    Iterator<T> from = take();
    return new Stream<T>(new Ahead<T>() {
      private long left = count;

      boolean advance() {
        if (left <= 0 || !from.hasNext()) return false;
        left--;
        value = from.next();
        return true;
      }
    }, closing);
  }

  public Stream<T> skip(long count) {
    if (count < 0) throw new IllegalArgumentException(String.valueOf(count));
    Iterator<T> from = take();
    return new Stream<T>(new Ahead<T>() {
      private long left = count;

      boolean advance() {
        for (; left > 0 && from.hasNext(); left--) from.next();
        if (!from.hasNext()) return false;
        value = from.next();
        return true;
      }
    }, closing);
  }

  public Stream<T> takeWhile(Predicate<T> test) {
    Iterator<T> from = take();
    return new Stream<T>(new Ahead<T>() {
      boolean advance() {
        if (!from.hasNext()) return false;
        value = from.next();
        return test.test(value);
      }
    }, closing);
  }

  public Stream<T> dropWhile(Predicate<T> test) {
    Iterator<T> from = take();
    return new Stream<T>(new Ahead<T>() {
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

  public void forEach(Consumer<T> action) {
    Iterator<T> from = take();
    while (from.hasNext()) action.accept(from.next());
  }

  public void forEachOrdered(Consumer<T> action) {
    forEach(action);
  }

  public Object[] toArray() {
    return toList().toArray();
  }

  public <A> A[] toArray(IntFunction<A[]> create) {
    List<T> all = toList();
    A[] out = create.apply(all.size());
    for (int i = 0; i < out.length; i++) out[i] = (A) all.get(i);
    return out;
  }

  public List<T> toList() {
    ArrayList<T> all = new ArrayList<T>();
    forEach(value -> all.add(value));
    return Collections.unmodifiableList(all);
  }

  public T reduce(T start, BinaryOperator<T> join) {
    Iterator<T> from = take();
    T sum = start;
    while (from.hasNext()) sum = join.apply(sum, from.next());
    return sum;
  }

  public Optional<T> reduce(BinaryOperator<T> join) {
    Iterator<T> from = take();
    if (!from.hasNext()) return Optional.empty();
    T sum = from.next();
    while (from.hasNext()) sum = join.apply(sum, from.next());
    return Optional.of(sum);
  }

  public <U> U reduce(U start, BiFunction<U, T, U> join, BinaryOperator<U> combine) {
    Iterator<T> from = take();
    U sum = start;
    while (from.hasNext()) sum = join.apply(sum, from.next());
    return sum;
  }

  public <R, A> R collect(Collector<? super T, A, R> collector) {
    Iterator<T> from = take();
    A parts = collector.supplier().get();
    BiConsumer<A, ? super T> add = collector.accumulator();
    while (from.hasNext()) add.accept(parts, from.next());
    return collector.finisher().apply(parts);
  }

  public <R> R collect(Supplier<R> create, BiConsumer<R, T> add, BiConsumer<R, R> combine) {
    R parts = create.get();
    forEach(value -> add.accept(parts, value));
    return parts;
  }

  public Optional<T> min(Comparator<T> order) {
    return reduce((a, b) -> order.compare(a, b) <= 0 ? a : b);
  }

  public Optional<T> max(Comparator<T> order) {
    return reduce((a, b) -> order.compare(a, b) >= 0 ? a : b);
  }

  public long count() {
    Iterator<T> from = take();
    long count = 0;
    for (; from.hasNext(); count++) from.next();
    return count;
  }

  public boolean anyMatch(Predicate<T> test) {
    Iterator<T> from = take();
    while (from.hasNext()) {
      if (test.test(from.next())) return true;
    }
    return false;
  }

  public boolean allMatch(Predicate<T> test) {
    return !anyMatch(value -> !test.test(value));
  }

  public boolean noneMatch(Predicate<T> test) {
    return !anyMatch(test);
  }

  public Optional<T> findFirst() {
    Iterator<T> from = take();
    return from.hasNext() ? Optional.of(from.next()) : Optional.empty();
  }

  public Optional<T> findAny() {
    return findFirst();
  }

  public Iterator<T> iterator() {
    return take();
  }

  public boolean isParallel() {
    return false;
  }

  public Stream<T> sequential() {
    return this;
  }

  public Stream<T> parallel() {
    return this;
  }

  public Stream<T> unordered() {
    return this;
  }

  public Stream<T> onClose(Runnable action) {
    Runnable before = closing;
    return new Stream<T>(take(), () -> {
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
