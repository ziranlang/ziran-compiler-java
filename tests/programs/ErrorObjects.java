import java.util.*;
public class ErrorObjects {
  static Exception get(Runnable r) {
    try {
      r.run();
    } catch (RuntimeException e) {
      return e;
    }
    return null;
  }
  static <T> String gen(T t) {
    return t + "|" + t.toString() + "|" + String.valueOf(t) + "|" + Objects.toString(t);
  }
  static String obj(Object o) {
    return o + "|" + o.toString() + "|" + String.valueOf(o) + "|"
        + o.getClass().getName() + "|" + String.format("%s", o) + "|"
        + new StringBuilder().append(o);
  }
  public static void main(String[] a) {
    int[] n = new int[1];
    int z = 0;
    boolean yes = a.length == 0;
    Object[] kinds = {get(() -> n[3] = 1), get(() -> System.out.print(1 / z)),
        get(() -> { throw new IllegalStateException("own"); }),
        get(() -> Integer.parseInt("x")), get(() -> List.of(1).get(4)),
        get(() -> new ArrayList<Integer>().iterator().next()),
        get(() -> Collections.emptyList().add(null)),
        get(() -> Objects.requireNonNull(null, "nothing")), get(() -> {
          Object s = "s";
          Integer i = (Integer) s;
        })};
    for (Object o : kinds) {
      System.out.println(o instanceof ClassCastException ? o.getClass() : o);
      if (o instanceof ClassCastException)
        continue;
      System.out.println(obj(o));
      System.out.println(gen(o));
    }
    Exception e = get(() -> n[2]++);
    System.out.println(yes ? e.getClass() : e);
    System.out.println(yes ? e : "none");
    Object t = yes ? e : 1;
    System.out.println(t + " " + t.equals(e) + " " + (t.hashCode() == e.hashCode())
        + " " + (t instanceof IndexOutOfBoundsException));
    List<Object> l = new ArrayList<>(List.of(e, "x"));
    System.out.println(l + " " + Arrays.asList(e, 1) + " " + Map.of("k", e) + " "
        + Optional.of(e) + " " + Arrays.toString(new Object[] {e}));
    Throwable c = new RuntimeException(e);
    System.out.println(c + " " + c.getCause() + " " + c.getMessage());
    Object oc = c;
    System.out.println(oc);
    StackOverflowError so = null;
    try {
      deep(1);
    } catch (StackOverflowError x) {
      Object ox = x;
      System.out.println(ox.getClass() + " " + ox);
    }
  }
  static int deep(int i) {
    return deep(i + 1) + 1;
  }
}
