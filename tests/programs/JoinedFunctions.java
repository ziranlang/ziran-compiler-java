import java.util.*;
import java.util.function.*;
/** andThen, compose, and, or and negate with lambdas and method references. */
public class JoinedFunctions {
  static int twice(int v) { return v * 2; }
  public static void main(String[] args) {
    Function<Integer, Integer> f = x -> x + 1;
    System.out.println(f.andThen(y -> y * 2).apply(5) + " " + f.andThen(JoinedFunctions::twice).apply(5) + " " + f.andThen(f).apply(1));
    System.out.println(f.compose((Integer z) -> z - 3).apply(5) + " " + f.compose((String s) -> s.length()).apply("four"));
    Function<Integer, String> text = f.andThen(v -> "v" + v);
    System.out.println(text.apply(1) + text.andThen(String::length).apply(99));
    Predicate<String> p = String::isEmpty;
    System.out.println(p.negate().and(s -> s.length() > 1).test("ab") + " " + p.or(s -> s.startsWith("a")).test("ab") + " " + Predicate.not(p).test(""));
    BiFunction<Integer, Integer, Integer> b = Integer::sum;
    System.out.println(b.andThen(v -> "r" + v).apply(1, 2));
    BinaryOperator<Integer> m = BinaryOperator.minBy(Comparator.naturalOrder());
    System.out.println(m.apply(3, 2) + " " + m.andThen(v -> v * 1.5).apply(4, 6));
    IntPredicate q = v -> v > 3;
    System.out.println(q.and(v -> v < 9).test(5) + " " + q.negate().test(5) + " " + q.or(v -> v == 1).test(1));
    IntUnaryOperator o = v -> v + 1;
    System.out.println(o.andThen(v -> v * 2).applyAsInt(4) + " " + o.compose(v -> v * 2).applyAsInt(4));
    DoubleUnaryOperator d = Math::sqrt;
    System.out.println(d.andThen(v -> v / 2).applyAsDouble(16));
    Consumer<String> c = x -> System.out.print(x + " ");
    c.andThen(x -> System.out.println(x + "!")).accept("h");
    BiConsumer<String, Integer> pair = (k, v) -> System.out.print(k + v + " ");
    pair.andThen((k, v) -> System.out.println(v + k)).accept("k", 7);
    BiPredicate<String, Integer> has = (s, n) -> s.length() == n;
    System.out.println(has.and((s, n) -> n > 1).test("ab", 2) + " " + has.negate().test("ab", 2));
  }
}
