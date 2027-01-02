package java.util.stream;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IntSummaryStatistics;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.LongSummaryStatistics;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;
import java.util.function.ToLongFunction;

/** The usual ways to gather the values of a stream. */
public class Collectors {
  /** The parts that one collector keeps, for another one to add to. */
  private static class Cell<A> {
    A value;

    Cell(A value) {
      this.value = value;
    }
  }

  private Collectors() {
  }

  private static <A> A never(A a, A b) {
    throw new UnsupportedOperationException();
  }

  /** A collector without parts to join, as no stream is split here. */
  private static <T, A, R> Collector<T, A, R> with(Supplier<A> create, BiConsumer<A, T> add,
      Function<A, R> finish) {
    return Collector.of(create, add, (a, b) -> Collectors.never(a, b), finish);
  }

  public static <T, C extends Collection<T>> Collector<T, C, C> toCollection(Supplier<C> create) {
    return Collector.of(create, (all, value) -> all.add(value), (a, b) -> {
      a.addAll(b);
      return a;
    });
  }

  public static <T> Collector<T, List<T>, List<T>> toList() {
    return Collector.of(() -> new ArrayList<T>(), (all, value) -> all.add(value), (a, b) -> {
      a.addAll(b);
      return a;
    });
  }

  public static <T> Collector<T, Set<T>, Set<T>> toSet() {
    return Collector.of(() -> new HashSet<T>(), (all, value) -> all.add(value), (a, b) -> {
      a.addAll(b);
      return a;
    });
  }

  public static <T> Collector<T, List<T>, List<T>> toUnmodifiableList() {
    return collectingAndThen(toList(), all -> List.copyOf(all));
  }

  public static <T> Collector<T, Set<T>, Set<T>> toUnmodifiableSet() {
    return collectingAndThen(toSet(), all -> Set.copyOf(all));
  }

  public static Collector<CharSequence, List<CharSequence>, String> joining() {
    return joining("", "", "");
  }

  public static Collector<CharSequence, List<CharSequence>, String> joining(CharSequence between) {
    return joining(between, "", "");
  }

  public static Collector<CharSequence, List<CharSequence>, String> joining(CharSequence between, CharSequence before,
      CharSequence after) {
    return collectingAndThen(toList(), all -> before + String.join(between, all) + after);
  }

  public static <T, U, A, R> Collector<T, A, R> mapping(Function<T, U> change, Collector<U, A, R> next) {
    BiConsumer<A, U> add = next.accumulator();
    return with(next.supplier(), (parts, value) -> add.accept(parts, change.apply(value)), next.finisher());
  }

  public static <T, U, A, R> Collector<T, A, R> flatMapping(Function<T, Stream<U>> change, Collector<U, A, R> next) {
    BiConsumer<A, U> add = next.accumulator();
    return with(next.supplier(), (parts, value) -> {
      Stream<U> inner = change.apply(value);
      if (inner != null) inner.forEach(item -> add.accept(parts, item));
    }, next.finisher());
  }

  public static <T, A, R> Collector<T, A, R> filtering(Predicate<T> test, Collector<T, A, R> next) {
    BiConsumer<A, T> add = next.accumulator();
    return with(next.supplier(), (parts, value) -> {
      if (test.test(value)) add.accept(parts, value);
    }, next.finisher());
  }

  public static <T, A, R, V> Collector<T, A, V> collectingAndThen(Collector<T, A, R> next, Function<R, V> change) {
    Function<A, R> finish = next.finisher();
    return Collector.of(next.supplier(), next.accumulator(), next.combiner(),
        parts -> change.apply(finish.apply(parts)));
  }

  public static <T> Collector<T, Cell<Long>, Long> counting() {
    return with(() -> new Cell<Long>(0L), (cell, value) -> cell.value = cell.value + 1, cell -> cell.value);
  }

  public static <T> Collector<T, Cell<T>, Optional<T>> minBy(Comparator<T> order) {
    return reducing((a, b) -> order.compare(a, b) <= 0 ? a : b);
  }

  public static <T> Collector<T, Cell<T>, Optional<T>> maxBy(Comparator<T> order) {
    return reducing((a, b) -> order.compare(a, b) >= 0 ? a : b);
  }

  public static <T> Collector<T, Cell<T>, T> reducing(T start, BinaryOperator<T> join) {
    return with(() -> new Cell<T>(start), (cell, value) -> cell.value = join.apply(cell.value, value),
        cell -> cell.value);
  }

  public static <T> Collector<T, Cell<T>, Optional<T>> reducing(BinaryOperator<T> join) {
    return with(() -> new Cell<T>(null),
        (cell, value) -> cell.value = cell.value == null ? value : join.apply(cell.value, value),
        cell -> Optional.ofNullable(cell.value));
  }

  public static <T, U> Collector<T, Cell<U>, U> reducing(U start, Function<T, U> change, BinaryOperator<U> join) {
    return with(() -> new Cell<U>(start), (cell, value) -> cell.value = join.apply(cell.value, change.apply(value)),
        cell -> cell.value);
  }

  public static <T, K> Collector<T, Map<K, Object>, Map<K, List<T>>> groupingBy(Function<T, K> key) {
    return groupingBy(key, () -> new HashMap<K, List<T>>(), toList());
  }

  public static <T, K, A, D> Collector<T, Map<K, Object>, Map<K, D>> groupingBy(Function<T, K> key,
      Collector<T, A, D> next) {
    return groupingBy(key, () -> new HashMap<K, D>(), next);
  }

  public static <T, K, A, D, M extends Map<K, D>> Collector<T, Map<K, Object>, M> groupingBy(Function<T, K> key,
      Supplier<M> create, Collector<T, A, D> next) {
    Supplier<A> parts = next.supplier();
    BiConsumer<A, T> add = next.accumulator();
    Function<A, D> finish = next.finisher();
    return with(() -> (Map<K, Object>) create.get(), (groups, value) -> {
      K name = key.apply(value);
      if (name == null) throw new NullPointerException("element cannot be mapped to a null key");
      if (!groups.containsKey(name)) groups.put(name, parts.get());
      add.accept((A) groups.get(name), value);
    }, groups -> {
      groups.replaceAll((name, group) -> finish.apply((A) group));
      return (M) groups;
    });
  }

  public static <T, K> Collector<T, Map<K, Object>, ConcurrentMap<K, List<T>>> groupingByConcurrent(
      Function<T, K> key) {
    return groupingByConcurrent(key, toList());
  }

  public static <T, K, A, D> Collector<T, Map<K, Object>, ConcurrentMap<K, D>> groupingByConcurrent(
      Function<T, K> key, Collector<T, A, D> next) {
    Supplier<ConcurrentMap<K, D>> create = () -> new ConcurrentHashMap<K, D>();
    return groupingBy(key, create, next);
  }

  public static <T, K, A, D, M extends ConcurrentMap<K, D>> Collector<T, Map<K, Object>, M> groupingByConcurrent(
      Function<T, K> key, Supplier<M> create, Collector<T, A, D> next) {
    return groupingBy(key, create, next);
  }

  public static <T, K, U> Collector<T, ConcurrentMap<K, U>, ConcurrentMap<K, U>> toConcurrentMap(
      Function<T, K> key, Function<T, U> value) {
    return Collector.of(() -> new ConcurrentHashMap<K, U>(), (all, item) -> {
      K name = Objects.requireNonNull(key.apply(item));
      U next = Objects.requireNonNull(value.apply(item));
      U old = all.putIfAbsent(name, next);
      if (old != null) {
        throw new IllegalStateException(
            "Duplicate key " + name + " (attempted merging values " + old + " and " + next + ")");
      }
    }, (a, b) -> Collectors.never(a, b));
  }

  public static <T, K, U> Collector<T, ConcurrentMap<K, U>, ConcurrentMap<K, U>> toConcurrentMap(
      Function<T, K> key, Function<T, U> value, BinaryOperator<U> join) {
    return toConcurrentMap(key, value, join, () -> new ConcurrentHashMap<K, U>());
  }

  public static <T, K, U, M extends ConcurrentMap<K, U>> Collector<T, M, M> toConcurrentMap(
      Function<T, K> key, Function<T, U> value, BinaryOperator<U> join, Supplier<M> create) {
    return Collector.of(create, (all, item) -> all.merge(key.apply(item), value.apply(item), join),
        (a, b) -> Collectors.never(a, b));
  }

  public static <T> Collector<T, Map<Boolean, Object>, Map<Boolean, List<T>>> partitioningBy(Predicate<T> test) {
    return partitioningBy(test, toList());
  }

  public static <T, A, D> Collector<T, Map<Boolean, Object>, Map<Boolean, D>> partitioningBy(Predicate<T> test,
      Collector<T, A, D> next) {
    Supplier<A> parts = next.supplier();
    return groupingBy(value -> test.test(value), () -> {
      Map<Boolean, Object> both = new LinkedHashMap<Boolean, Object>();
      both.put(false, parts.get());
      both.put(true, parts.get());
      return (Map<Boolean, D>) both;
    }, next);
  }

  public static <T, K, U> Collector<T, Map<K, U>, Map<K, U>> toMap(Function<T, K> key, Function<T, U> value) {
    return Collector.of(() -> new HashMap<K, U>(), (all, item) -> {
      K name = key.apply(item);
      U next = Objects.requireNonNull(value.apply(item));
      U old = all.putIfAbsent(name, next);
      if (old != null) {
        throw new IllegalStateException(
            "Duplicate key " + name + " (attempted merging values " + old + " and " + next + ")");
      }
    }, (a, b) -> Collectors.never(a, b));
  }

  public static <T, K, U> Collector<T, Map<K, U>, Map<K, U>> toMap(Function<T, K> key, Function<T, U> value,
      BinaryOperator<U> join) {
    return toMap(key, value, join, () -> new HashMap<K, U>());
  }

  public static <T, K, U, M extends Map<K, U>> Collector<T, M, M> toMap(Function<T, K> key, Function<T, U> value,
      BinaryOperator<U> join, Supplier<M> create) {
    return Collector.of(create, (all, item) -> all.merge(key.apply(item), value.apply(item), join),
        (a, b) -> Collectors.never(a, b));
  }

  public static <T, K, U> Collector<T, Map<K, U>, Map<K, U>> toUnmodifiableMap(Function<T, K> key,
      Function<T, U> value) {
    return collectingAndThen(toMap(key, value), all -> Map.copyOf(all));
  }

  public static <T, K, U> Collector<T, Map<K, U>, Map<K, U>> toUnmodifiableMap(Function<T, K> key,
      Function<T, U> value, BinaryOperator<U> join) {
    return collectingAndThen(toMap(key, value, join), all -> Map.copyOf(all));
  }

  public static <T, A, B, X, Y, R> Collector<T, Object[], R> teeing(Collector<T, A, X> first, Collector<T, B, Y> second,
      BiFunction<X, Y, R> join) {
    return with(() -> new Object[] {first.supplier().get(), second.supplier().get()}, (parts, value) -> {
      first.accumulator().accept((A) parts[0], value);
      second.accumulator().accept((B) parts[1], value);
    }, parts -> join.apply(first.finisher().apply((A) parts[0]), second.finisher().apply((B) parts[1])));
  }

  public static <T> Collector<T, IntSummaryStatistics, IntSummaryStatistics> summarizingInt(ToIntFunction<T> change) {
    return Collector.of(() -> new IntSummaryStatistics(), (all, value) -> all.accept(change.applyAsInt(value)),
        (a, b) -> Collectors.never(a, b));
  }

  public static <T> Collector<T, IntSummaryStatistics, Integer> summingInt(ToIntFunction<T> change) {
    return collectingAndThen(summarizingInt(change), all -> (int) all.getSum());
  }

  public static <T> Collector<T, IntSummaryStatistics, Double> averagingInt(ToIntFunction<T> change) {
    return collectingAndThen(summarizingInt(change), all -> all.getAverage());
  }

  public static <T> Collector<T, LongSummaryStatistics, LongSummaryStatistics> summarizingLong(ToLongFunction<T> change) {
    return Collector.of(() -> new LongSummaryStatistics(), (all, value) -> all.accept(change.applyAsLong(value)),
        (a, b) -> Collectors.never(a, b));
  }

  public static <T> Collector<T, LongSummaryStatistics, Long> summingLong(ToLongFunction<T> change) {
    return collectingAndThen(summarizingLong(change), all -> all.getSum());
  }

  public static <T> Collector<T, LongSummaryStatistics, Double> averagingLong(ToLongFunction<T> change) {
    return collectingAndThen(summarizingLong(change), all -> all.getAverage());
  }

  public static <T> Collector<T, DoubleSummaryStatistics, DoubleSummaryStatistics> summarizingDouble(ToDoubleFunction<T> change) {
    return Collector.of(() -> new DoubleSummaryStatistics(), (all, value) -> all.accept(change.applyAsDouble(value)),
        (a, b) -> Collectors.never(a, b));
  }

  public static <T> Collector<T, DoubleSummaryStatistics, Double> summingDouble(ToDoubleFunction<T> change) {
    return collectingAndThen(summarizingDouble(change), all -> all.getSum());
  }

  public static <T> Collector<T, DoubleSummaryStatistics, Double> averagingDouble(ToDoubleFunction<T> change) {
    return collectingAndThen(summarizingDouble(change), all -> all.getAverage());
  }
}
