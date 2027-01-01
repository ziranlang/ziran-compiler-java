import java.util.*;
import java.util.function.*;
public class SwitchValues {
  enum Color { RED, GREEN, BLUE }
  sealed interface Shape permits Sq, Ci {}
  record Sq(double s) implements Shape {
  }
  record Ci(float r) implements Shape {
  }
  static int code(Color c) {
    return switch (c) {
      case RED -> 1;
      case GREEN -> 2;
      case BLUE -> 3;
    };
  }
  static double area(Shape s) {
    return switch (s) {
      case Sq q -> q.s() * q.s();
      case Ci c -> c.r();
    };
  }
  static Object any(int i) {
    return switch (i) {
      case 0 -> 1;
      case 1 -> 2.0;
      case 2 -> 'c';
      case 3 -> 4L;
      case 4 -> "s";
      case 5 -> null;
      default -> 1.5f;
    };
  }
  static String old(int i) {
    return switch (i) {
      case 1:
      case 2:
        String t = "low";
        yield t + i;
      case 3:
        if (i > 2)
          yield "mid";
      default:
        yield "high";
    };
  }
  static int look(String s) {
    int total = switch (s) {
      case "a", "b" -> {
        int n = 0;
        for (int i = 0; i < 5; i++) {
          if (i == 3)
            yield n;
          n += i;
        }
        yield - 1;
      }
      case "c" -> throw new IllegalStateException("c!");
      default -> s.length();
    };
    return total * 2;
  }
  static double widen(int i) {
    double d = switch (i) {
      case 0 -> 1;
      case 1 -> 2.5f;
      default -> 3L;
    };
    return d;
  }
  public static void main(String[] a) {
    for (Color c : Color.values())
      System.out.print(code(c));
    System.out.println(area(new Sq(2)) + " " + area(new Ci(3)));
    for (int i = 0; i < 7; i++) {
      Object o = any(i);
      System.out.print(o + ":" + (o == null ? "" : o.getClass().getSimpleName()) + " ");
    }
    System.out.println();
    for (int i = 0; i < 5; i++)
      System.out.print(old(i) + " ");
    System.out.println();
    System.out.println(look("a") + " " + look("zzz"));
    try {
      look("c");
    } catch (IllegalStateException e) {
      System.out.println(e.getMessage());
    }
    System.out.println(widen(0) + widen(1) + widen(2));
    try {
      code(null);
    } catch (NullPointerException e) {
      System.out.println("npe");
    }
    try {
      look(null);
    } catch (NullPointerException e) {
      System.out.println("npe");
    }
    int k = 2;
    System.out.println(switch (k) {
      case 1 -> 1;
      default -> 2.0;
    });
    var v = switch (k) {
      case 1 -> 'a';
      default -> 98;
    };
    System.out.println(v);
    var w = switch (k) {
      case 1 -> "x";
      default -> 98;
    };
    System.out.println(w);
    System.out.println(1 + switch (k) {
      case 2 -> 3;
      default -> 4;
    });
    System.out.println("t" + switch (k) {
      case 2 -> 3f;
      default -> 4;
    } + 'c');
    Supplier<Integer> s = switch (k) {
      case 2 -> () -> 7;
      default -> () -> 8;
    };
    System.out.println(s.get());
    List<Double> l = new ArrayList<>();
    l.add(switch (k) {
      case 2 -> 3.0;
      default -> null;
    });
    System.out.println(l);
    boolean t = k > 1;
    Object o1 = t ? 1 : 2.0;
    Object o2 = t ? 1.0 : "x";
    Object o3 = t ? null : 1.0;
    Object o4 = t ? 'a' : 1;
    Object o5 = t ? (Integer) 5 : (Double) 2.0;
    Object o6 = t ? 'a' : k;
    Double dd = t ? 1.0 : null;
    Number nn = t ? 1 : 2.0f;
    Comparable<?> cc = t ? 1L : "s";
    System.out.println(o1 + " " + o2 + " " + o3 + " " + o4 + " " + o5 + " " + o6 + " "
        + dd + " " + nn + " " + cc);
    long lg = t ? 1 : 2L;
    float ff = t ? 1 : 2.5f;
    System.out.println(lg + " " + ff);
    short sh = 3;
    byte by = 4;
    Object o7 = t ? sh : by;
    Object o8 = t ? sh : 1;
    Object o9 = t ? by : k;
    System.out.println(o7.getClass() + " " + o8.getClass() + " " + o9.getClass());
    Integer in = null;
    try {
      int z = t ? in : 0;
    } catch (NullPointerException e) {
      System.out.println("npe");
    }
    Boolean bb = t ? Boolean.TRUE : false;
    System.out.println(bb);
    System.out.println((t ? 1 : 0) + "" + (t ? "a" : (Object) 7) + (t ? 1.0 : 2));
    Color cq = Color.RED;
    switch (cq) {
      case RED:
        System.out.println("red");
      case GREEN:
        System.out.println("green");
        break;
      default:
        System.out.println("no");
    }
    Short sx = 3;
    switch (sx) {
      case 3 -> System.out.println("three");
      default -> System.out.println("other");
    }
  }
}
