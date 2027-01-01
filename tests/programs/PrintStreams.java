import java.io.PrintStream;
/** System.out and System.err as values. */
public class PrintStreams {
  static void dump(PrintStream out, int n) { out.println("n " + n); out.print(n); out.println(); out.printf("%d-%s%n", n, "x"); }
  public static void main(String[] args) {
    dump(System.out, 3);
    dump(System.err, 4);
    try { throw new IllegalStateException("bad"); } catch (IllegalStateException e) { System.err.println(e); }
    PrintStream keep = System.out; keep.println("kept " + 1.5f);
    System.out.println("end");
  }
}
