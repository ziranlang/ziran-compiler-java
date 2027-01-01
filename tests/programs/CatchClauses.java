import java.io.*;
public class CatchClauses {
  static class Own extends RuntimeException {
    Own() {
      super("own");
    }
  }
  static class Checked extends Exception {
    Checked(String s, Throwable c) {
      super(s, c);
    }
  }
  static class Fatal extends Error {}
  interface R {
    void run() throws Throwable;
  }
  static String one(R r) {
    try {
      try {
        r.run();
      } catch (Exception e) {
        return "exception " + e;
      }
    } catch (Throwable t) {
      return "passed " + t;
    }
    return "none";
  }
  static String two(R r) {
    try {
      try {
        r.run();
      } catch (RuntimeException e) {
        return "runtime " + e;
      }
    } catch (Throwable t) {
      return "passed " + t;
    }
    return "none";
  }
  static String three(R r) {
    try {
      try {
        r.run();
      } catch (Error e) {
        return "error " + e;
      }
    } catch (Throwable t) {
      return "passed " + t;
    }
    return "none";
  }
  static String four(R r) {
    try {
      try {
        r.run();
      } catch (IOException e) {
        return "io " + e;
      }
    } catch (Throwable t) {
      return "passed " + t;
    }
    return "none";
  }
  static String five(R r) {
    try {
      try {
        r.run();
      } catch (IndexOutOfBoundsException | Checked e) {
        Object o = e;
        return "index " + o;
      }
    } catch (Throwable t) {
      return "passed " + t;
    }
    return "none";
  }
  static void all(R r) {
    System.out.println(one(r));
    System.out.println(two(r));
    System.out.println(three(r));
    System.out.println(four(r));
    System.out.println(five(r));
  }
  static int deep(int i) {
    return deep(i + 1) + 1;
  }
  public static void main(String[] a) {
    int[] n = new int[1];
    all(() -> {});
    all(() -> { throw new Own(); });
    all(() -> { throw new Checked("c", new Own()); });
    all(() -> { throw new Fatal(); });
    all(() -> { throw new AssertionError("x"); });
    all(() -> n[4]++);
    all(() -> { throw new FileNotFoundException("f"); });
    all(() -> deep(0));
    all(() -> { throw new InterruptedException("i"); });
    all(() -> { throw new UncheckedIOException("u", new IOException("z")); });
    all(() -> "a".charAt(1));
    all(() -> new FileReader("/none/x"));
    Object o = null;
    try {
      o.hashCode();
    } catch (Exception e) {
      System.out.println(e.getClass());
    }
    try {
      throw new Checked("t", null);
    } catch (Checked e) {
      System.out.println(e.getMessage() + e.getCause());
    } finally {
      System.out.println("finally");
    }
    try {
      try {
        n[1] = 0;
      } finally {
        System.out.println("f1");
      }
    } catch (RuntimeException e) {
      Throwable t = e;
      System.out.println(t);
      StackTraceElement[] s = t.getStackTrace();
      System.out.println(s != null);
    }
    try {
      throw(Error) new AssertionError(1);
    } catch (Error e) {
      System.out.println(e + " " + e.getCause());
    }
    RuntimeException kept = null;
    try {
      n[7] = 1;
    } catch (RuntimeException e) {
      kept = e;
    }
    try {
      throw kept;
    } catch (RuntimeException e) {
      System.out.println(e == kept);
    }
    try {
      System.out.println(n[9]);
    } catch (ArrayIndexOutOfBoundsException e) {
      Object[] q = {e};
      System.out.println(q[0] + " " + (q[0] instanceof RuntimeException) + " "
          + (q[0] instanceof Error));
    }
  }
}
