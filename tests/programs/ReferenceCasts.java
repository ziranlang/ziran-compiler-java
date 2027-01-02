import java.util.*;
import java.util.function.*;
public class ReferenceCasts {
  public static void main(String[] a) {
    Supplier<Integer> s = "abc" ::length;
    System.out.println(s.get());
    String t = "four";
    Supplier<Integer> r = t::length;
    System.out.println(r.get());
    Supplier<String> u = t.trim()::toUpperCase;
    System.out.println(u.get());
    Function<String, Integer> f = "a,b,c" ::indexOf;
    System.out.println(f.apply("b"));
    Object o = (Function<String, Integer>) String::length;
    System.out.println(((Function<String, Integer>) o).apply("four"));
  }
}
