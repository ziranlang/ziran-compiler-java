import java.util.*;
import java.util.function.*;
/** Overloads that differ in a generic parameter. */
public class GenericOverloads {
  enum E { A, B }
  static String f(List<String> a) { return "list " + a.size(); }
  static String f(Set<String> a) { return "set " + a.size(); }
  static String f(Map<String, List<Integer>> a) { return "map " + a.size(); }
  static <T> String g(Function<T, String> a, T b) { return "function " + a.apply(b); }
  static <T> String g(T a, E b) { return "value " + a + b; }
  <T extends Comparable<T>> T top(List<T> a, T b) { T m = b; for (T t : a) if (t.compareTo(m) > 0) m = t; return m; }
  <T> T top(List<T> a, Supplier<T> b) { return a.isEmpty() ? b.get() : a.get(0); }
  String h(List<String>[] a) { return "lists " + a.length; }
  String h(List<String> a) { return "list " + a; }
  GenericOverloads() {}
  GenericOverloads(List<String> a) { System.out.println("made of list " + a); }
  GenericOverloads(Map<String, String> a) { System.out.println("made of map " + a); }
  public static void main(String[] args) {
    List<String> l = new ArrayList<>(List.of("x", "y"));
    Set<String> s = new TreeSet<>(l);
    Map<String, List<Integer>> m = new HashMap<>();
    System.out.println(f(l) + f(s) + f(m) + f(new LinkedList<>()) + f(new HashSet<String>()));
    System.out.println(g(t -> t + "!", "q") + " " + g("v", E.B));
    GenericOverloads o = new GenericOverloads();
    System.out.println(o.top(List.of(3, 9, 4), 5) + " " + o.<String>top(new ArrayList<String>(), (Supplier<String>) () -> "made"));
    @SuppressWarnings("unchecked") List<String>[] ls = new List[2];
    System.out.println(o.h(ls) + o.h(l));
    new GenericOverloads(l); new GenericOverloads(Map.of("a", "b"));
  }
}
