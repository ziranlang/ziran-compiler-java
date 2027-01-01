package java.util.stream;

import java.util.function.BiConsumer;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.function.Supplier;

/** How to gather the values of a stream: into parts of the type A, which make the result R. */
public class Collector<T, A, R> {
  private final Supplier<A> create;
  private final BiConsumer<A, T> add;
  private final BinaryOperator<A> join;
  private final Function<A, R> finish;

  private Collector(Supplier<A> create, BiConsumer<A, T> add, BinaryOperator<A> join, Function<A, R> finish) {
    this.create = create;
    this.add = add;
    this.join = join;
    this.finish = finish;
  }

  public static <T, A, R> Collector<T, A, R> of(Supplier<A> create, BiConsumer<A, T> add, BinaryOperator<A> join,
      Function<A, R> finish) {
    return new Collector<T, A, R>(create, add, join, finish);
  }

  public static <T, R> Collector<T, R, R> of(Supplier<R> create, BiConsumer<R, T> add, BinaryOperator<R> join) {
    return new Collector<T, R, R>(create, add, join, parts -> parts);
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
}
