import java.util.*;
class ClassObjects {
  interface F {
    int f(int x);
  }
  static abstract class S implements F {}
  static class T extends S implements Comparable<T> {
    public int f(int x) {
      return x;
    }
    public int compareTo(T o) {
      return 0;
    }
  }
  enum E { ONE, TWO }
  record R(int x) {}
  static class P {
    int x;
    P(int x) {
      this.x = x;
    }
    @Override
    public boolean equals(Object o) {
      if (this == o)
        return true;
      if (o == null || getClass() != o.getClass())
        return false;
      return x == ((P) o).x;
    }
    @Override
    public int hashCode() {
      return x;
    }
    String n() {
      return getClass().getSimpleName() + (this.getClass() == P.class);
    }
  }
  static class Q extends P {
    Q() {
      super(1);
    }
  }
  static <X> X as(Class<X> c, Object o) {
    return c.cast(o);
  }
  public static void main(String[] a) {
    P p = new P(1);
    System.out.println(p.equals(new P(1)) + " " + p.equals(new Q()) + " " + p.equals("x")
        + " " + new Q().n() + " " + p.n());
    Object e = E.ONE;
    System.out.println(e.getClass().getName() + " " + E.TWO.getClass().getName() + " "
        + new R(3).getClass().getName());
    Object o = new Object() { int z; };
    System.out.println(o.getClass().getName() + "|" + o.getClass().getSimpleName() + "|"
        + o.getClass().getCanonicalName());
    class L {}
    System.out.println(new L().getClass().getName() + " " + L.class.getSimpleName() + " "
        + L.class.getCanonicalName());
    Runnable r = new Runnable() {
      public void run() {}
    };
    System.out.println(r.getClass().getName());
    System.out.println(T.class + " " + F.class + " " + int.class + " " + int[].class + " "
        + String[].class.getSimpleName() + " " + T.class.getCanonicalName());
    System.out.println(F.class.isAssignableFrom(T.class) + " "
        + S.class.isAssignableFrom(T.class) + " " + T.class.isAssignableFrom(S.class)
        + " " + Object.class.isAssignableFrom(T.class) + " "
        + Comparable.class.isAssignableFrom(T.class));
    for (Class<?> c = T.class; c != null; c = c.getSuperclass())
      System.out.println(c.getName() + " " + c.isInterface());
    for (E x : E.class.getEnumConstants()) System.out.println(x);
    Map<Class<?>, String> m = new HashMap<>();
    m.put(P.class, "p");
    m.put(Q.class, "q");
    System.out.println(m.get(p.getClass()) + m.get(new Q().getClass()) + m.get(T.class));
    System.out.println(as(P.class, p).x + " " + F.class.isInterface() + E.class.isEnum()
        + R.class.isRecord() + P.class.isInstance(new Q()) + Q.class.isInstance(p));
    try {
      as(Q.class, p);
      System.out.println("no");
    } catch (ClassCastException x) {
      System.out.println("cce");
    }
    Integer i = 5;
    Object s = "s";
    System.out.println(i.getClass().getSimpleName() + " " + s.getClass().getSimpleName()
        + " " + s.getClass());
    int[] k = {1};
    System.out.println(k.getClass().getSimpleName() + " " + k.getClass().getName());
    Boolean b = true;
    Object bo = b;
    System.out.println(bo.getClass().getName());
  }
}
