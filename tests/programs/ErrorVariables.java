import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
/** Variables, parameters and lists of the exceptions of the JDK. */
public class ErrorVariables {
  static class Own extends IOException { Own(String m) { super(m); } int code = 5; }
  static List<Exception> seen = new ArrayList<Exception>();
  static IOException last;
  static String b(IOException e) { return e.getMessage() + " " + (e instanceof FileNotFoundException); }
  static Throwable root(Throwable t) { while (t.getCause() != null) t = t.getCause(); return t; }
  static void a(int n) throws IOException {
    switch (n) {
      case 1: throw new IOException("io");
      case 2: throw new IllegalStateException("state", new FileNotFoundException("file"));
      case 3: throw new Own("own");
      case 4: throw new FileNotFoundException("gone");
      default: throw new ArrayIndexOutOfBoundsException("no " + n);
    }
  }
  public static void main(String[] x) {
    for (int i = 1; i < 6; i++) {
      try { a(i); }
      catch (Own e) { System.out.println("own " + e.code + b(e)); }
      catch (FileNotFoundException e) { System.out.println("file " + b(e)); seen.add(e); }
      catch (IOException e) { last = e; System.out.println(b(last)); seen.add(e); }
      catch (IllegalStateException e) { RuntimeException r = e; System.out.println(r.getMessage() + root(e).getMessage()); seen.add(r); }
      catch (RuntimeException e) { Exception copy = e; System.out.println(copy.getMessage() + " " + copy); seen.add(copy); }
    }
    IllegalArgumentException none = null;
    System.out.println(seen.size() + " " + (none == null) + " " + seen.get(0).getMessage() + " " + last);
  }
}
