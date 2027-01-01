import java.util.Locale;
public class TextFormats {
  public static void main(String[] args) {
    float f = 1.234f;
    double d = 1234567.891;
    int n = -42;
    long l = 9876543210L;
    char c = 'x';
    boolean b = true;
    Integer box = 7;
    String s = null;
    Object o = "obj";
    System.out.println(String.format("%02d|%5d|%-5d|%+d|%,d|%(d|%x|%X|%o|%08.3f|%s", 5,
        42, 42, 42, 1234567, n, n, 255, 8, f, n));
    System.out.println(
        String.format("%.2f %s %s %s %s %c %b %s %s", f, f, 2f, d, 3.0, c, b, c, s));
    System.out.println(String.format("Time: %d:%02d", 3, 7)
        + String.format("%d %s %x", l, l, l)
        + String.format("%5s|%-5s|%.1s|%S", "ab", "ab", "ab", "ab"));
    System.out.println(String.format("%e %.3e %g %.0f %.1f %.2f %.2f %f", d, 0.00012345,
        0.5, 2.5, 0.05, 1.005, 0.125, 1f / 3));
    System.out.println(String.format("%2$s %1$s %<s %s %% %n", "a", "b")
        + "%d-%s".formatted(box, o) + "x".formatted());
    System.out.println(String.format(Locale.US, "%.1f%%", 45.678f)
        + String.format("%d", box) + String.format("%s %s", new Object[] {"p", "q"})
        + String.format("%6.2f|%-8.1f|% d", -3.14159, 2.25, 5));
    try {
      String.format("%d", 1.5f);
    } catch (Exception e) {
      System.out.println(e.getMessage());
    }
    try {
      String.format("%s %s", 1);
    } catch (Exception e) {
      System.out.println(e.getMessage());
    }
    System.out.println(String.format("%.3f %.3f %,.2f %05d %s", Double.NaN,
        Double.POSITIVE_INFINITY, 1234567.895, -42, true));
  }
}
