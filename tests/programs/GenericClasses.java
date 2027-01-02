import java.util.*;
public class GenericClasses {
  static <E> String n(E v) {
    return "" + v.getClass();
  }
  static class H<E> {
    E v;
    H(E v) {
      this.v = v;
    }
    String n() {
      return v.getClass() + "!";
    }
    String s() {
      return v.getClass().getSimpleName();
    }
  }
  public static void main(String[] a) {
    System.out.println(n(5));
    System.out.println(n("x"));
    System.out.println(n(1.5));
    System.out.println(new H<Object>('c').n());
    System.out.println(new H<>(1.5f).s() + new H<>(5L).n());
    Object o = Collections.checkedList(new ArrayList(), String.class);
    try {
      ((List) o).add(1.5);
    } catch (RuntimeException e) {
      System.out.println(e);
    }
  }
}
