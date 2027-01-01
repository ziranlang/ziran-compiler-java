import java.util.Comparator;
import java.util.function.Function;
public class FunctionValues {
  static int use(Comparator<String> c) { return c.compare("a", "b"); }
  static Comparator<String> f;
  static int key(Function<String, Integer> k) { return k.apply("abc"); }
  public static void main(String[] s) {
    Comparator<String> a = (x, y) -> x.compareTo(y);
    System.out.println(use(a) + a.compare("c", "b"));
    System.out.println(use(new Comparator<String>() {
      public int compare(String x, String y) { return 9; }
    }));
    f = String::compareTo;
    System.out.println(f.compare("q", "r"));
    System.out.println(key(String::length) + key(x -> x.indexOf("c")));
    System.out.println(key(new Function<String, Integer>() {
      public Integer apply(String x) { return 5; }
    }));
  }
}
