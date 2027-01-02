public class BasicClasses {
  static <E> String n(E v) {
    Class<?> c = v.getClass();
    return "" + c + c.getSuperclass() + c.getSuperclass().getSuperclass()
        + Number.class.isAssignableFrom(c) + Comparable.class.isInstance(v)
        + c.getSimpleName() + c.isAssignableFrom(Integer.class);
  }
  public static void main(String[] a) {
    System.out.println(n(5));
    System.out.println(n("s") + n('c') + n(2.5f) + n(true) + n(6L));
    System.out.println(new Object[] {1}.getClass().getSuperclass());
  }
}
