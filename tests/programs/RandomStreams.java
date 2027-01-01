import java.util.*;
import java.util.function.*;
import java.util.stream.*;
/** Streams of random numbers, and lambdas after a cast. */
public class RandomStreams {
  interface Step { int next(int a); }
  public static void main(String[] args) {
    Random r = new Random(3);
    System.out.println(r.ints(3).boxed().toList() + " " + r.ints(4, 0, 10).boxed().toList() + " " + r.ints(-5, 5).limit(3).sum());
    System.out.println(r.longs(2).boxed().toList() + " " + r.longs(3, 0, 100).sum() + " " + r.longs(2, 5, 13).sum());
    System.out.println(r.doubles(2).sum() + " " + r.doubles(2, 5.0, 6.5).sum() + " " + r.doubles().limit(1).sum() + " " + r.nextInt());
    try { r.ints(-1); } catch (IllegalArgumentException e) { System.out.println(e.getMessage()); }
    try { r.ints(3, 3); } catch (IllegalArgumentException e) { System.out.println(e.getMessage()); }
    Object o = (Supplier<String>) () -> "made";
    System.out.println(((Supplier<?>) o).get() + " " + ((Step) a -> a + 1).next(4) + " " + ((Function<Integer, Integer>) (Integer x) -> x * 2).apply(5));
  }
}
