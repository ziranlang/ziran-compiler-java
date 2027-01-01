package java.util.stream;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.function.Supplier;

/** How to gather the values of a stream: into parts of the type A, which make the result R. */
public class Collector<T, A, R> {
  /** What a stream may assume. These streams work in order, so nothing depends on it. */
  public enum Characteristics {
    CONCURRENT,
    UNORDERED,
    IDENTITY_FINISH
  }

  private final Supplier<A> create;
  private final BiConsumer<A, T> add;
  private final BinaryOperator<A> join;
  private final Function<A, R> finish;
  private final Collector.Characteristics[] traits;

  private Collector(Supplier<A> create, BiConsumer<A, T> add, BinaryOperator<A> join, Function<A, R> finish,
      Collector.Characteristics[] traits) {
    this.create = create;
    this.add = add;
    this.join = join;
    this.finish = finish;
    this.traits = traits;
  }

  public static <T, A, R> Collector<T, A, R> of(Supplier<A> create, BiConsumer<A, T> add, BinaryOperator<A> join,
      Function<A, R> finish) {
    return new Collector<T, A, R>(create, add, join, finish, new Collector.Characteristics[] {});
  }

  public static <T, A, R> Collector<T, A, R> of(Supplier<A> create, BiConsumer<A, T> add, BinaryOperator<A> join,
      Function<A, R> finish, Collector.Characteristics a) {
    return new Collector<T, A, R>(create, add, join, finish, new Collector.Characteristics[] {a});
  }

  public static <T, A, R> Collector<T, A, R> of(Supplier<A> create, BiConsumer<A, T> add, BinaryOperator<A> join,
      Function<A, R> finish, Collector.Characteristics a, Collector.Characteristics b) {
    return new Collector<T, A, R>(create, add, join, finish, new Collector.Characteristics[] {a, b});
  }

  public static <T, A, R> Collector<T, A, R> of(Supplier<A> create, BiConsumer<A, T> add, BinaryOperator<A> join,
      Function<A, R> finish, Collector.Characteristics a, Collector.Characteristics b, Collector.Characteristics c) {
    return new Collector<T, A, R>(create, add, join, finish, new Collector.Characteristics[] {a, b, c});
  }

  public static <T, R> Collector<T, R, R> of(Supplier<R> create, BiConsumer<R, T> add, BinaryOperator<R> join) {
    return new Collector<T, R, R>(create, add, join, parts -> parts, new Collector.Characteristics[] {Collector.Characteristics.IDENTITY_FINISH});
  }

  public static <T, R> Collector<T, R, R> of(Supplier<R> create, BiConsumer<R, T> add, BinaryOperator<R> join,
      Collector.Characteristics a) {
    return new Collector<T, R, R>(create, add, join, parts -> parts, new Collector.Characteristics[] {a, Collector.Characteristics.IDENTITY_FINISH});
  }

  public static <T, R> Collector<T, R, R> of(Supplier<R> create, BiConsumer<R, T> add, BinaryOperator<R> join,
      Collector.Characteristics a, Collector.Characteristics b) {
    return new Collector<T, R, R>(create, add, join, parts -> parts, new Collector.Characteristics[] {a, b, Collector.Characteristics.IDENTITY_FINISH});
  }

  public Supplier<A> supplier() {
    return create;
  }

  public BiConsumer<A, T> accumulator() {
    return add;
  }

  public BinaryOperator<A> combiner() {
    return join;
  }

  public Function<A, R> finisher() {
    return finish;
  }

  public Set<Collector.Characteristics> characteristics() {
    EnumSet<Collector.Characteristics> all = EnumSet.noneOf(Collector.Characteristics.class);
    for (Collector.Characteristics trait : traits) all.add(trait);
    return Collections.unmodifiableSet(all);
  }
}
