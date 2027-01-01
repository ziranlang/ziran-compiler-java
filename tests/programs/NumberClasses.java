import java.util.*;
import java.util.function.*;
import java.util.stream.*;
public class NumberClasses {
  record Pt(Double x, float y, long z, Character c, Object o) {
  }
  static abstract class Shape<T extends Number & Comparable<T>> {
    T v;
    Shape(T v) {
      this.v = v;
    }
    int cmp(T o) {
      return v.compareTo(o);
    }
    double twice() {
      return v.doubleValue() * 2;
    }
  }
  static class Real extends Shape<Double> {
    Real(double d) {
      super(d);
    }
  }
  static class Lng extends Shape<Long> {
    Lng(Long d) {
      super(d);
    }
    @Override
    double twice() {
      return v + 0.5;
    }
  }
  static double total(Object... all) {
    double t = 0;
    for (Object o : all) {
      if (o instanceof Number n)
        t += n.doubleValue();
      else if (o instanceof Character c)
        t += c;
    }
    return t;
  }
  static double sum(double... d) {
    double t = 0;
    for (double x : d)
      t += x;
    return t;
  }
  static String kinds(Object... o) {
    StringBuilder b = new StringBuilder();
    for (Object x : o)
      b.append(x == null ? "null" : x.getClass().getSimpleName()).append(' ');
    return b.toString();
  }
  static <T extends Comparable<T>> T max(List<T> l) {
    T m = l.get(0);
    for (T t : l)
      if (t.compareTo(m) > 0)
        m = t;
    return m;
  }
  static Object[] swap(Object[] a) {
    Object t = a[0];
    a[0] = a[1];
    a[1] = t;
    return a;
  }
  public static void main(String[] a) {
    Pt p = new Pt(1.0, 2, 3, 'c', 4f);
    System.out.println(p + " " + p.equals(new Pt(1.0, 2f, 3L, 'c', 4f))
        + p.equals(new Pt(1.0, 2f, 3L, 'c', 4.0)) + " " + p.hashCode());
    double px = p.x();
    System.out.println(px + p.c() + " " + p.c());
    Real r = new Real(2);
    Lng g = new Lng(3L);
    System.out.println(
        r.twice() + " " + g.twice() + " " + r.cmp(1.0) + g.cmp(3L) + r.v + g.v);
    System.out.println(total(1, 2.5, 'a', 3L, "x", 1f) + sum() + sum(1, 2f, 'a'));
    System.out.println(kinds(
        1, 1L, 1f, 1.0, 'c', (short) 1, (byte) 1, true, "s", null, new int[0], p));
    System.out.println(max(List.of(1.0, 3.0, 2.0)) + " " + max(List.of('a', 'z')) + " "
        + max(Arrays.asList(5L, 7L)) + max(List.of(1, 9)));
    List<Double> l = Stream.of(3.0, 1.0, 2.0).sorted().collect(Collectors.toList());
    System.out.println(l + " " + l.stream().mapToDouble(x -> x).sum() + " "
        + l.stream().mapToDouble(Double::doubleValue).max().getAsDouble() + " "
        + l.stream().reduce(0.0, Double::sum) + l.stream().reduce(Double::max).get());
    System.out.println(DoubleStream.of(1, 2).boxed().collect(Collectors.toList()) + ""
        + LongStream.range(0, 3).boxed().toList()
        + IntStream.range(0, 3).mapToObj(i -> (char) ('a' + i)).toList()
        + IntStream.range(0, 3).asDoubleStream().boxed().toList());
    System.out.println(
        Stream.of("a", "bb", "cc")
            .collect(Collectors.groupingBy(String::length, Collectors.counting()))
        + " " + Stream.of(1, 2).collect(Collectors.averagingInt(x -> x))
        + Stream.of(1, 2).collect(Collectors.summingLong(x -> x))
        + Stream.of(1.5, 2.5).collect(Collectors.summarizingDouble(x -> x)));
    System.out.println("hello".chars()
            .mapToObj(c -> (char) c)
            .map(String::valueOf)
            .collect(Collectors.joining("-")));
    Map<String, Double> m = new TreeMap<>();
    m.merge("a", 1.0, Double::sum);
    m.merge("a", 2.0, Double::sum);
    m.compute("b", (k, v) -> v == null ? 1 : v + 1.0);
    m.computeIfPresent("b", (k, v) -> v * 3);
    m.computeIfAbsent("c", k -> 9.0);
    m.putIfAbsent("c", 0.0);
    m.replaceAll((k, v) -> v + 1);
    System.out.println(m + " " + m.getOrDefault("z", 5.0) + m.values()
        + m.entrySet().iterator().next().getValue());
    double got = m.get("a");
    for (Map.Entry<String, Double> e : m.entrySet()) {
      e.setValue(e.getValue() / 2);
      got += e.getValue();
    }
    System.out.println(got + " " + m);
    Map<Double, String> md = new HashMap<>();
    md.put(1.0, "one");
    System.out.println(md.get(1.0) + md.get(1) + md);
    EnumMap<Thread.State, Long> em = null;
    Object o = 5.0;
    if (o instanceof Double d && d > 4)
      System.out.println(d + 1);
    System.out.println(switch (o) {
      case Integer i -> "int" + i;
      case Double d when d > 9 -> "big";
      case Double d -> "dbl" + d;
      default -> "?";
    });
    Object[] os = swap(new Object[] {1.0, 'x'});
    System.out.println(os[0] + " " + os[1]);
    double back = (double) os[1];
    char ch = (char) os[0];
    System.out.println(back + " " + ch);
    try {
      Integer bad = (Integer) os[1];
    } catch (ClassCastException e) {
      System.out.println("cce");
    }
    try {
      float bad = (float) os[1];
    } catch (ClassCastException e) {
      System.out.println("cce");
    }
    Number n = (Number) os[1];
    System.out.println(n.intValue());
    Comparable<Double> cd = 2.0;
    System.out.println(cd.compareTo(3.0));
    Comparator<Double> cmp = Comparator.comparingDouble(x -> - x);
    l.sort(cmp);
    System.out.println(l);
    l.sort(Comparator.naturalOrder());
    System.out.println(l);
    l.sort(null);
    Collections.reverse(l);
    System.out.println(l + " " + Collections.frequency(l, 1.0) + l.remove(1.0) + l);
    List<Long> ll = new ArrayList<>(List.of(5L, 6L));
    ll.remove(5L);
    ll.remove(0);
    System.out.println(ll);
    List<Character> lc = new ArrayList<>();
    for (char c = 'a'; c < 'd'; c++)
      lc.add(c);
    String s = "";
    for (char c : lc)
      s += c;
    System.out.println(s + lc + lc.contains('b') + lc.indexOf('c'));
    Deque<Double> dq = new ArrayDeque<>();
    dq.push(1.0);
    dq.addLast(2.0);
    double top = dq.pop() + dq.peek();
    System.out.println(top + "" + dq);
    double[] prim = l.stream().mapToDouble(Double::doubleValue).toArray();
    System.out.println(prim.length + Arrays.toString(prim));
    Float ff = null;
    System.out.println("null " + ff);
    float[] fs = new float[2];
    fs[0] = l.get(0).floatValue();
    fs[1] = (float) (double) l.get(0);
    System.out.println(fs[0] + fs[1]);
    AbstractMap.SimpleEntry<Integer, Float> se = new AbstractMap.SimpleEntry<>(1, 2f);
    System.out.println(se);
    int h = Objects.hash(1.5f, 'c', 3L, 2.0) + Arrays.asList(1.0, 2.0).hashCode()
        + Double.valueOf(7).hashCode() + Map.of(1.0, 2f).hashCode();
    System.out.println(h);
    long cnt = l.stream().filter(x -> x > 1).count();
    System.out.println(cnt);
    Iterator<Double> it = l.iterator();
    double acc = 0;
    while (it.hasNext())
      acc += it.next();
    System.out.println(acc);
    Function<Object, String> fs1 = String::valueOf;
    System.out.println(fs1.apply(1.0) + fs1.apply('c'));
    Callable2<Double> c2 = () -> 1;
  }
  interface Callable2<T> {
    Object call();
  }
}
