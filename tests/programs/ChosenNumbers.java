import java.util.*;
public class ChosenNumbers {
  static double sum(Collection<? extends Number> c) {
    double s = 0;
    for (Number n : c)
      s += n.doubleValue();
    return s;
  }
  static <T extends Number> T big(List<T> l) {
    T b = l.get(0);
    for (T t : l)
      if (t.doubleValue() > b.doubleValue())
        b = t;
    return b;
  }
  static String kind(Number n) {
    return n.getClass().getSimpleName() + n + "/" + n.intValue() + "/" + n.longValue()
        + "/" + n.floatValue();
  }
  public static void main(String[] a) {
    List<Integer> i = new ArrayList<>(List.of(3, 1));
    System.out.println(sum(i) + " " + sum(List.of(1.5, 2.0)) + " "
        + sum(List.of(1, 2.5f, 3L)) + " " + big(i) + " " + big(List.of(1.0, 2.0)));
    List<Number> n = new ArrayList<>();
    n.add(1);
    n.add(2.0);
    n.add(3L);
    n.add(4f);
    n.addAll(i);
    n.addAll(List.of(7.0));
    System.out.println(n);
    for (Number x : n)
      System.out.print(kind(x) + " ");
    System.out.println();
    Number x = 5;
    Number y = 2.0;
    Number z = i.get(0);
    System.out.println(kind(x) + kind(y) + kind(z));
    Number[] arr = {1, 2.0, 3f};
    System.out.println(Arrays.toString(arr));
    Map<String, Number> m = new TreeMap<>();
    m.put("a", 1);
    m.put("b", 1.0);
    System.out.println(m + " " + m.get("b").intValue() + m.get("a").equals(1)
        + m.get("b").equals(1.0) + m.get("b").equals(1));
    Number c = true ? 1 : 2.0;
    System.out.println(c);
    Object o = n.get(1);
    System.out.println(o + " " + (o instanceof Double) + (o instanceof Integer)
        + (n.get(0) instanceof Integer));
    PriorityQueue<Number> q = new PriorityQueue<Number>(List.of(3, 1));
    System.out.println(q.peek());
    System.out.println(
        new ArrayList<Number>(List.of(1, 2.5)) + "" + new ArrayList<Number>(i));
    Object[] os = {1, 2.0, "x", 3L, 'c', 2f};
    System.out.println(Arrays.toString(os));
    List<Object> lo = new ArrayList<>();
    lo.add(1.0);
    lo.add(2f);
    System.out.println(lo);
    lo.addAll(List.of(1.0));
    lo.addAll(Arrays.asList(5.0, 6.0f));
    System.out.println(lo);
    Object dl = List.of(1.0, 2.0);
    System.out.println(dl);
  }
}
