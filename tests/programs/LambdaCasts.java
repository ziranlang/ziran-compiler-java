import java.util.*;
import java.util.function.*;
public class LambdaCasts {
  interface Obs {
    void up(String s);
  }
  interface Two {
    int f(int a);
    default int g() {
      return 1;
    }
  }
  public static void main(String[] a) {
    Object[] all = {(Obs) s
        -> System.out.println("got " + s),
        (Runnable) () -> System.out.println("run"), (Two) x -> x + 1};
    ((Obs) all[0]).up("x");
    ((Runnable) all[1]).run();
    System.out.println(((Two) all[2]).f(4) + ((Two) all[2]).g());
    System.out.println((all[0] instanceof Obs) + " " + (all[1] instanceof Obs) + " "
        + (all[1] instanceof Runnable));
    try {
      Two t = (Two) all[0];
      System.out.println("no");
    } catch (ClassCastException e) {
      System.out.println("cast");
    }
    Object o = (Function<String, Integer>) String::length;
    Supplier<Integer> su = (Supplier<Integer>) "abc" ::length;
    System.out.println(su.get());
    System.out.println(((Function<String, Integer>) o).apply("four") + " "
        + (o instanceof Function) + (o instanceof Supplier));
  }
}
