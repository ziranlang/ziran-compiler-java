import java.util.*;
import java.util.function.*;
class ClassNames {
  interface Shape {
    default String id() {
      return getClass().getSimpleName();
    }
  }
  static class Sq implements Shape {
    final Runnable r = new Runnable() {
      public void run() {
        System.out.println("r " + getClass().getName());
      }
    };
  }
  static class Ci extends Sq {
    Ci() {
      this(1);
    }
    Ci(int a) {
      System.out.println(getClass().getName());
    }
  }
  class In {
    String n() {
      return getClass().getName() + ClassNames.this.getClass().getName();
    }
  }
  enum Op {
    ADD {
      int f(int a) {
        return a + 1;
      }
    },
    SUB {
      int f(int a) {
        return a - 1;
      }
    };
    abstract int f(int a);
  }
  static abstract class Comp {}
  static class Pos extends Comp {
    float x = 1;
  }
  static class Vel extends Comp {
    float y = 2;
  }
  static class Ent {
    private final Map<Class<? extends Comp>, Comp> m = new HashMap<>();
    void add(Comp c) {
      m.put(c.getClass(), c);
    }
    <T extends Comp> T get(Class<T> t) {
      return t.cast(m.get(t));
    }
    boolean has(Class<? extends Comp> t) {
      return m.containsKey(t);
    }
  }
  static class Bus {
    Map<Class<?>, List<Consumer<Object>>> l = new HashMap<>();
    <E> void on(Class<E> t, Consumer<E> c) {
      l.computeIfAbsent(t, k -> new ArrayList<>()).add(o -> c.accept(t.cast(o)));
    }
    void fire(Object e) {
      List<Consumer<Object>> x = l.get(e.getClass());
      if (x != null)
        for (Consumer<Object> c : x) c.accept(e);
    }
  }
  static void two() {
    class L {}
    System.out.println(new L().getClass().getName());
    Object o = new Object() {};
    System.out.println(o.getClass().getName());
  }
  static void three() {
    class L {}
    System.out.println(new L().getClass().getName());
  }
  public static void main(String[] a) throws Exception {
    Sq s = new Ci();
    s.r.run();
    System.out.println(s.id() + new Sq().id());
    ClassNames g = new ClassNames();
    System.out.println(g.new In().n());
    System.out.println(Op.ADD.getClass().getName() + " "
        + Op.ADD.getDeclaringClass().getName() + " " + Op.SUB.f(3));
    Ent e = new Ent();
    e.add(new Pos());
    System.out.println(
        e.get(Pos.class).x + " " + e.has(Vel.class) + " " + e.get(Vel.class));
    e.add(new Vel());
    System.out.println(e.get(Vel.class).y);
    Bus b = new Bus();
    b.on(Pos.class, p -> System.out.println("pos " + p.x));
    b.on(String.class, q -> System.out.println("s " + q.length()));
    b.fire(new Pos());
    b.fire("abc");
    b.fire(new Vel());
    two();
    three();
    Pos p = Pos.class.getDeclaredConstructor().newInstance();
    System.out.println(p.x);
    try {
      throw new IllegalStateException("x");
    } catch (RuntimeException x) {
      System.out.println(x.getClass().getName() + " " + x.getClass().getSimpleName() + " "
          + (x.getClass() == IllegalStateException.class));
    }
    List<Integer> li = new ArrayList<>();
    System.out.println(li.getClass().getName() + " " + li.getClass().getSimpleName());
    Supplier<String> su = () -> "q";
    System.out.println(su.get());
    Class<?>[] cs = {Pos.class, Vel.class};
    for (Class<?> c : cs) System.out.println(c.getSimpleName());
    switch (s.getClass().getSimpleName()) {
      case "Ci":
        System.out.println("ci");
        break;
      default:
        System.out.println("other");
    }
  }
}
