import java.io.*;
import java.util.*;
class ExceptionTypes {
  static class Own extends RuntimeException {
    int code = 3;
    Own(String m) {
      super(m);
    }
  }
  static class Quiet extends Exception {
    public String toString() {
      return "quiet";
    }
    public String getMessage() {
      return "shh";
    }
  }
  static String kind(Object o) {
    return (o instanceof Throwable) + " " + (o instanceof Exception) + " "
        + (o instanceof RuntimeException) + " " + (o instanceof IllegalArgumentException)
        + " " + (o instanceof IOException) + " " + (o instanceof Own) + " "
        + (o instanceof Error);
  }
  public static void main(String[] a) {
    Object[] all = {new Throwable("t"), new Exception("e"), new RuntimeException("r"),
        new IllegalArgumentException("i"), new NumberFormatException("n"),
        new IOException("io"), new FileNotFoundException("f"), new Own("o"), new Quiet(),
        new Error("x"), new AssertionError("y"), "text", null, 4};
    for (Object o : all) System.out.println(kind(o));
    Exception e = new Own("own");
    System.out.println(e);
    System.out.println("" + e + " " + e.getMessage());
    if (e instanceof Own)
      System.out.println(((Own) e).code);
    if (e instanceof Own w)
      System.out.println(w.code + w.getMessage());
    System.out.println(new Quiet());
    System.out.println(new Quiet().getMessage());
    Own n = null;
    System.out.println(n);
    System.out.println("n" + n);
    try {
      int[] q = new int[1];
      q[3] = 1;
    } catch (RuntimeException x) {
      System.out.println((x instanceof IndexOutOfBoundsException) + " "
          + (x instanceof ArrayIndexOutOfBoundsException) + " "
          + (x instanceof NullPointerException));
    }
    try {
      new ArrayList<Integer>().get(0);
    } catch (Exception x) {
      System.out.println((x instanceof IndexOutOfBoundsException) + " " + x);
    }
    try {
      Integer.parseInt("zz");
    } catch (Exception x) {
      System.out.println((x instanceof NumberFormatException) + " " + x.getMessage());
    }
    StringBuilder sb = new StringBuilder();
    sb.append(e);
    System.out.println(sb);
    System.out.println(String.valueOf(e));
    System.out.println(Arrays.asList(new Own("l"), new RuntimeException("m")));
  }
}
