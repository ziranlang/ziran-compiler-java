import java.util.*;
public class SharedTypes {
  static class A {
    public String toString() {
      return "A";
    }
  }
  static class B extends A {
    public String toString() {
      return "B";
    }
  }
  static class C extends A {
    public String toString() {
      return "C";
    }
  }
  static int count(Collection<? extends A> c) {
    return c.size();
  }
  static void show(List<Object> l) {
    System.out.println(l);
  }
  public static void main(String[] a) {
    List<Object> x = List.of("a", 2, 3.5, 'c');
    System.out.println(x);
    List<Object> y = Arrays.asList("a", 2, null);
    System.out.println(y);
    show(List.of(1, "z"));
    show(Arrays.asList(1, "z", true));
    List<A> z = List.of(new B(), new C());
    System.out.println(z + " " + count(z) + count(List.of(new B())));
    List<B> b = new ArrayList<>(List.of(new B()));
    List<A> w = new ArrayList<>(b);
    w.addAll(b);
    w.add(new C());
    System.out.println(w);
    Set<A> s = new LinkedHashSet<>(b);
    System.out.println(s);
    Map<String, B> mb = new HashMap<>();
    mb.put("r", new B());
    Map<String, A> ma = new TreeMap<>(mb);
    ma.putAll(mb);
    System.out.println(ma);
    var v = List.of("a", 2);
    System.out.println(v.get(0) + " " + v.size());
    for (Object o : List.of("s", 4))
      System.out.print(o + ";");
    System.out.println();
    System.out.println(new ArrayList<Object>(Arrays.asList(1, "b")).contains("b") + " "
        + new ArrayDeque<Object>(List.of(1, "b")).size()
        + Collections.max(Arrays.asList(3, 7))
        + new HashSet<Object>(List.of("u")).contains("u"));
    Object[] arr = List.of("a", 2).toArray();
    System.out.println(arr.length + Arrays.toString(arr));
    System.out.println(
        Arrays.asList(new A(), new B()).get(1) + " " + List.of(new B(), new A()));
  }
}
