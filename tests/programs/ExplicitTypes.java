import java.util.*;
import java.util.function.*;
/** Types that a call names before the method. */
public class ExplicitTypes {
  static <T> List<T> twice(T value) { List<T> out = new ArrayList<>(); out.add(value); out.add(value); return out; }
  <T extends Comparable<T>> T most(T a, T b) { return a.compareTo(b) > 0 ? a : b; }
  static <K, V> Map<K, V> one(K k, V v) { Map<K, V> m = new HashMap<>(); m.put(k, v); return m; }
  String show() { return this.<String>most("a", "b") + this.<Integer>most(3, 2); }
  public static void main(String[] args) {
    List<String> none = Collections.<String>emptyList();
    System.out.println(none.size() + " .<not a type> " + '<');
    List<String> two = ExplicitTypes.<String>twice("x"); // a comment with .<T>
    System.out.println(two + " " + new ExplicitTypes().<String>most("p", "q") + new ExplicitTypes().show());
    Map<String, List<Integer>> map = ExplicitTypes.<String, List<Integer>>one("k", Arrays.<Integer>asList(1, 2, 3));
    System.out.println(map.get("k").get(1) + 1);
    Supplier<List<String>> s = Collections::<String>emptyList;
    System.out.println(s.get().isEmpty() + " " + Optional.<String>empty().isPresent() + " " + List.<Integer>of(1, 2).size());
    Comparator<String> c = Comparator.<String>naturalOrder();
    System.out.println(c.compare("a", "b"));
  }
}
