import java.io.*;
public class Resources {
  static class Door implements AutoCloseable {
    final String name;
    final boolean bad;
    Door(String name, boolean bad) {
      this.name = name;
      this.bad = bad;
      System.out.println("open " + name);
    }
    void close(int how) {
      System.out.println("other");
    }
    @Override
    public void close() throws IOException {
      System.out.println("close " + name);
      if (bad)
        throw new IOException("stuck " + name);
    }
  }
  static int run(boolean first, boolean second, boolean body) throws IOException {
    try (Door in = new Door("a", first); var with = new Door("b", second)) {
      if (body)
        throw new IllegalStateException("body " + in.name + with.name);
      return 3;
    }
  }
  static void show(boolean a, boolean b, boolean c) {
    try {
      System.out.println(run(a, b, c));
    } catch (Exception e) {
      System.out.println(e);
      for (Throwable t : e.getSuppressed())
        System.out.println("  " + t);
    }
  }
  public static void main(String[] args) throws Exception {
    show(false, false, false);
    show(true, true, true);
    show(true, false, false);
    show(true, true, false);
    Door kept = new Door("kept", false);
    try (kept; Door none = null) {
      System.out.println("use");
    }
    for (int i = 0; i < 3; i++)
      try (Reader r = new StringReader("x" + i)) {
        if (i == 1)
          continue;
        r.read();
        System.out.println((char) r.read());
      }
  }
}
