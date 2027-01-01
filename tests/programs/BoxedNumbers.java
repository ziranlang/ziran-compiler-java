import java.util.*;
import java.util.function.*;
public class BoxedNumbers {
  interface Own {
    double apply(Double a, double b);
  }
  interface Gen<T> {
    T make(T a);
  }
  static double plus(double a, Double b) {
    return a + b;
  }
  static class P {
    final double v;
    Double w;
    P(double v, Double w) {
      this.v = v;
      this.w = w;
    }
    P(Double only) {
      this(only, only);
    }
    double get() {
      return v;
    }
    static <T> T id(T t) {
      return t;
    }
    void set(double d) {
      w = d;
    }
  }
  public static void main(String[] a) {
    List<Double> l = List.of(1.0, 2.0);
    Double d = l.get(1);
    DoubleUnaryOperator u = x -> x * 2;
    System.out.println(u.applyAsDouble(d) + u.applyAsDouble(l.get(0)));
    DoubleConsumer c = x -> System.out.println(x);
    c.accept(d);
    c.accept(l.get(0));
    Function<Double, Double> f = x -> x + 1;
    System.out.println(f.apply(3.0) + " " + f.apply(d));
    double r = f.apply(1.0);
    System.out.println(r);
    BiFunction<Double, Float, Object> bf = (x, y) -> x + y;
    System.out.println(bf.apply(1.0, 2f));
    Supplier<Long> s = () -> 5L;
    long k = s.get();
    System.out.println(k + s.get());
    ToDoubleFunction<Object> tf = o -> (Double) o;
    System.out.println(tf.applyAsDouble(1.5) + tf.applyAsDouble(d));
    BinaryOperator<Double> op = Double::sum;
    System.out.println(op.apply(1.0, d));
    UnaryOperator<Float> uf = x -> - x;
    System.out.println(uf.apply(2f));
    IntFunction<Character> ch = i -> (char) ('a' + i);
    char got = ch.apply(1);
    System.out.println(got + "" + ch.apply(2));
    Predicate<Long> p = x -> x > 3;
    System.out.println(p.test(4L));
    Own o = (x, y) -> x - y;
    System.out.println(o.apply(d, l.get(0)) + o.apply(5.0, 1));
    Gen<Short> g = x -> (short) (x + 1);
    short sh = g.make((short) 4);
    System.out.println(sh + " " + g.make(sh));
    System.out.println(plus(d, 1.0) + plus(1, d));
    P q = new P(d, 3.0);
    System.out.println(q.get() + q.w + new P(4.0).v + new P(d).w);
    q.set(d);
    q.w += 1;
    q.w++;
    System.out.println(q.w);
    System.out.println(P.id(1.0) + " " + P.id('c') + P.<Object>id(2f) + P.id(7L));
    Double nul = null;
    try {
      double z = nul;
    } catch (NullPointerException e) {
      System.out.println("npe");
    }
    try {
      plus(nul, 1.0);
    } catch (NullPointerException e) {
      System.out.println("npe");
    }
    Map<Character, Integer> m = new TreeMap<>();
    for (char x : "hello".toCharArray())
      m.merge(x, 1, Integer::sum);
    System.out.println(m + " " + m.get('l'));
    Map<Long, String> ml = new HashMap<>();
    ml.put(3L, "x");
    System.out.println(ml.get(3L) + ml.get(3) + ml.containsKey(3L));
    Set<Object> so =
        new LinkedHashSet<>(List.of(1, 1L, 1.0, 1f, 'a', (byte) 1, (short) 1));
    System.out.println(so.size() + " " + so + so.contains(1.0));
    Character cc = 'q';
    switch (cc) {
      case 'q':
        System.out.println("q");
    }
    Byte by = 3;
    by++;
    System.out.println(by + 1);
    Object ob = by;
    System.out.println(ob instanceof Byte);
    Long lo = 127L, lp = 127L;
    System.out.println((lo == lp) + " " + lo.equals(lp) + (lo == 127));
    Long ba = 1000L, bb = 1000L;
    System.out.println(ba == bb);
    System.out.println(ba.compareTo(bb) + Long.compare(ba, 5)
        + Double.valueOf("2").intValue() + Double.valueOf(3).hashCode()
        + Character.valueOf('x').charValue());
    boolean t = d > 1 ? true : false;
    Object tern = t ? 1 : 2.0;
    System.out.println(tern);
    Object te = t ? (Object) 1 : 2.0;
    System.out.println(te);
    Double td = t ? d : 0;
    System.out.println(td);
    double te2 = t ? d : 0;
    System.out.println(te2);
    Double nn = t ? null : 0.0;
    System.out.println(nn);
    Double[] arr = {3.0, 1.0};
    Arrays.sort(arr);
    System.out.println(Arrays.toString(arr) + Arrays.asList(arr));
    arr[0]++;
    arr[1] *= 2;
    System.out.println(arr[0] + arr[1]);
    Object[] os = {1.0, 'c', 2L};
    for (Object x : os)
      System.out.print(x.getClass().getSimpleName() + " ");
    Number n = d;
    System.out.println(n.intValue());
    List<Float> lf = new ArrayList<>(Collections.nCopies(2, 1f));
    lf.set(0, 3f);
    Collections.sort(lf);
    System.out.println(lf + " " + Collections.max(lf));
    float sum = 0;
    for (Float x : lf)
      sum += x;
    System.out.println(sum);
    System.out.println(String.format("%.1f %s %c %d", d, d, cc, lo) + String.valueOf(d)
        + d.toString() + Double.toString(d)
        + new StringBuilder().append(d).append(cc).append(lo));
    Optional<Long> ol = Optional.of(4L);
    System.out.println(ol.map(x -> x * 2).get() + ol.orElse(1L));
    char cz = cc;
    cc = 'r';
    cz += 1;
    System.out.println(cz + cc + "" + cc + (char) (cc + 1));
    System.out.println(Objects.equals(1.0, d / 2) + " " + (d.equals(2.0))
        + d.compareTo(1.0) + d.isNaN() + Math.max(d, l.get(0)) + Math.round(d)
        + (int) (double) d + d.longValue());
  }
}
