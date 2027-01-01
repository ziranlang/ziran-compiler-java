import java.util.*;
/** Records, their patterns and the patterns of switch. */
public class Records {
  static class Part0 {
    record P(int x, String s) {}
    static void main() {
       P p = new P(1, "a");
       System.out.println(p + " " + p.equals(new P(1, "a")) + p.equals(new P(2, "a")) + p.equals(null) + p.equals("x") + " " + p.hashCode());
    }
  }
  static class Part1 {
    record P(double d, float f, long l, char c, boolean b, byte y, short h) {}
    static void main() {
       P p = new P(1, 2, 3, 'a', true, (byte) 4, (short) 5);
       System.out.println(p + " " + p.hashCode() + " " + p.equals(new P(1, 2, 3, 'a', true, (byte) 4, (short) 5)) + new P(Double.NaN, 0f, 0, 'b', false, (byte) 0, (short) 0).equals(new P(Double.NaN, -0f, 0, 'b', false, (byte) 0, (short) 0)));
    }
  }
  static class Part2 {
    record P(String s, List<Double> l, P next) {}
    static void main() {
       P p = new P(null, List.of(1.0), null);
       P q = new P("q", null, p);
       System.out.println(q + " " + q.equals(new P("q", null, new P(null, List.of(1.0), null))));
    }
  }
  static class Part3 {
    record P(int x) { P { if (x < 0) { throw new IllegalArgumentException("neg"); } } P() { this(7); } static P of(int v) { return new P(v); } int twice() { return x * 2; } public String toString() { return "<" + x + ">"; } }
    static void main() {
       System.out.println(new P() + " " + P.of(3).twice() + " " + new P(4).equals(P.of(4)) + new P(4).hashCode());
       try { new P(-1); } catch (IllegalArgumentException e) { System.out.println(e.getMessage()); }
    }
  }
  static class Part4 {
    record P(int x, int y) {}
    static void main() {
       Map<P, String> m = new HashMap<>();
       m.put(new P(1, 2), "a");
       System.out.println(m.get(new P(1, 2)) + m.get(new P(2, 1)) + m + " " + new HashSet<>(List.of(new P(1, 1), new P(1, 2))).contains(new P(1, 1)) + List.of(new P(0, 0)).indexOf(new P(0, 0)));
    }
  }
  static class Part5 {
    record P<T>(T v, Object o, int[] a) {}
    static void main() {
       P<Integer> p = new P<>(3, 1f, null);
       System.out.println(p + " " + p.equals(new P<>(3, 1f, null)) + " " + p.v() + p.hashCode());
       Object o = p;
       System.out.println(o + " " + o.equals(p) + " " + (o.hashCode() == p.hashCode()) + (o instanceof P));
    }
  }
  static class Part6 {
    interface S { double area(); } record C(double r) implements S { public double area() { return r * r; } } record Q(double a, double b) implements S { public double area() { return a * b; } }
    static void main() {
       S[] all = {new C(2), new Q(2, 3)};
       for (S s : all) System.out.println(s + " " + s.area() + " " + (s instanceof Q q ? q.a() : 0));
       System.out.println(switch (all[1]) { case C c -> "c"; case Q(double a, double b) -> "q" + a + b; default -> "?"; });
    }
  }
  static class Part7 {
    record E() {} enum K { A } record W(K k, E e) {}
    static void main() {
       System.out.println(new E() + " " + new E().equals(new E()) + new E().hashCode() + " " + new W(K.A, new E()) + new W(K.A, null).equals(new W(K.A, null)));
    }
  }
  static class Part8 {
    record P(int x, int y) { P(int x) { this(x, 10); } P() { this(1); } P { x = Math.abs(x); } }
    static void main() {
       System.out.println(new P(-3, 2) + " " + new P(5) + " " + new P());
    }
  }
  static class Part9 {
    record P(int x, int y) { P(int x, int y) { this.x = x + 1; this.y = y; } static final P ZERO = new P(0, 0); P plus(P o) { return new P(x + o.x, y() + o.y); } }
    static void main() {
       System.out.println(P.ZERO.plus(new P(1, 1)) + " " + P.ZERO.x());
    }
  }
  static class Part10 {
    sealed interface S permits C, Q {} record C(double r) implements S {} record Q(S a, Object b) implements S {} static String f(S s) { return switch (s) { case C(double r) when r > 5 -> "big" + r; case C(var r) -> "c" + r; case Q(C(double x), Integer i) -> "qi" + x + i; case Q(Q(S p, var q), var u) -> "qq" + p + q; case Q(S a, Object b) -> "q" + a + b; }; }
    static void main() {
       System.out.println(f(new C(7)) + f(new C(1)) + f(new Q(new C(2), 3)) + f(new Q(new Q(null, 1f), 2)) + f(new Q(new C(2), "t")));
    }
  }
  static class Part11 {
    static String f(Object o) { return switch (o) { case null -> "null"; case String s when s.length() > 3 -> "long " + s; case String s -> s; case Integer i when i > 9 -> { int k = i * 2; yield "int" + k; } case List<?> l -> "list" + l.size(); case int[] a -> "ints" + a.length; default -> throw new IllegalStateException("no " + o); }; }
    static void main() {
       System.out.println(f(null) + f("a") + f("hello") + f("b") + f(12) + f(List.of(1)) + f(new int[3]));
       try { f(2.5); } catch (IllegalStateException e) { System.out.println(e.getMessage()); }
    }
  }
  static class Part12 {
    enum K { A, B } static void f(K k, Object o) { switch (k) { case A -> System.out.println("a"); case null, default -> System.out.println("none"); } switch (o) { case K q when q == K.B: System.out.println("B"); break; case K q: System.out.println("K" + q.ordinal()); break; case Character c: System.out.println("char " + c); break; default: System.out.println("end"); } }
    static void main() {
       f(null, K.B); f(K.A, K.A); f(K.B, 'x');
    }
  }
  static class Part13 {
    record P(int x, Object y) {}
    static void main() {
       Object o = new P(4, "t");
       if (o instanceof P(int x, String y) && x > 3) System.out.println(x + y);
       if (!(o instanceof P(var x, Integer y))) System.out.println("no");
       if (o instanceof P(int x, var z)) System.out.println(x);
    }
  }
  static class Part14 {
    static String f(String o) { return switch (o) { case null -> "null"; case "a", "b" -> "letter"; case "c" -> "c"; default -> o; }; }
    static void main() {
       System.out.println(f(null) + f("a") + f("b") + f("c") + f("d"));
    }
  }
  public static void main(String[] args) {
    Part0.main();
    Part1.main();
    Part2.main();
    Part3.main();
    Part4.main();
    Part5.main();
    Part6.main();
    Part7.main();
    Part8.main();
    Part9.main();
    Part10.main();
    Part11.main();
    Part12.main();
    Part13.main();
    Part14.main();
  }
}
