import java.util.ArrayList;
import java.util.List;
import java.util.function.*;
public class MethodReferences {
  interface Act {
    void run(float delta);
  }
  static class P {
    String n;
    P(String n) { this.n = n; }
    void act(float d) { System.out.println(n + " acts " + d); }
  }
  public static void main(String[] s) {
    Supplier<String> up = "low" ::toUpperCase;
    System.out.println(up.get());
    Act a = new P("loc")::act;
    a.run(2.5f);
    List<String> j = new ArrayList<>();
    j.add("q");
    j.forEach(System.out::println);
    j.sort(String::compareTo);
    IntFunction<String[]> arr = String[] ::new;
    System.out.println(arr.apply(3).length);
  }
}
