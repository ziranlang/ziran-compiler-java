import java.util.*;
public class NumberArguments {
  static <T> String show(T t) {
    return "" + t;
  }
  static class Cell<T> {
    T v;
    Cell(T v) {
      this.v = v;
    }
    T get() {
      return v;
    }
    public String toString() {
      return "<" + v + ">";
    }
  }
  public static void main(String[] a) {
    List<Double> d = new ArrayList<>();
    d.add(1.0);
    d.add(2.5);
    System.out.println(d);
    double x = d.get(0) + 1;
    System.out.println(d.get(0) + " " + x);
    Map<String, Float> m = new HashMap<>();
    m.put("k", 3f);
    System.out.println(m + " " + m.get("k"));
    Object o = d;
    System.out.println(o);
    Collection<?> c = d;
    System.out.println(c + show(4.0) + show(d) + show(7L));
    System.out.println(new Cell<>(5.0) + "" + new Cell<Float>(6f).get());
    Optional<Double> p = Optional.of(8.0);
    System.out.println(p);
    System.out.println(d.stream().map(q -> q * 2).toList());
    System.out.println(Objects.hash(1.0, 2f, 3L) + " " + d.hashCode() + " "
        + Objects.hashCode(9.0) + " " + List.of(1L, 2L).hashCode() + " "
        + new HashSet<>(d));
    System.out.println(d.contains(1.0) + " " + d.contains(1) + " " + d.indexOf(2.5)
        + " " + d.equals(List.of(1.0, 2.5)) + List.of(1.0).equals(List.of(1)) + " "
        + new Cell<Object>(1.0).v.equals(1));
  }
}
