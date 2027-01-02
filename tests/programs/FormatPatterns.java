import java.util.*;
import java.math.*;
public class FormatPatterns {
  static class P implements Formattable {
    public void formatTo(Formatter f, int flags, int w, int p) {
      f.format("<%d,%d,%d>", flags, w, p);
    }
  }
  static class Q {
    public int hashCode() {
      return 255;
    }
    public String toString() {
      return "q";
    }
  }
  static void t(String p, Object... a) {
    String r;
    try {
      r = String.format(p, a);
    } catch (RuntimeException e) {
      r = e.getClass().getSimpleName() + ": " + e.getMessage();
    }
    System.out.println(p + " -> [" + r + "]");
  }
  public static void main(String[] x) {
    t("%d %5d %-5d| %05d %,d %(d %+d % d", 1, 2, 3, 4, 1234567, -8, 9, 10);
    t("%x %X %#x %08x %o %#o", 255, 255, 255, 255, 8, 8);
    t("%x %x %x %o", (byte) -1, (short) -1, -1L, -1);
    t("%d %d", new BigInteger("123456789012345678901234567890"), Long.MIN_VALUE);
    t("%x %,d %(d %+x", new BigInteger("-255"), new BigInteger("123456789012"),
        new BigInteger("-5"), new BigInteger("77"));
    t("%f %.0f %.1f %10.3f|%-10.2f|%010.2f %,.2f %+.1f %(.1f % .1f", 1.5, 2.5, 0.05, Math.PI,
        Math.E, -3.14159, 1234567.891, 2.0, -3.0, 4.0);
    t("%e %.0e %E %12.3e %#.0f %#.0e", 12345.678, 9.9e10, 1e-10, 0.0, 3.0, 3.0);
    t("%g %g %g %.3g %G %g", 0.0001, 123456.789, 1e10, 0.00001234, 1e-5, 0.0);
    t("%a %A %.3a %.1a %a %a %20.2a %-12a| %012a", 1.0, 255.5, Math.PI, 1.99, 0.0, Double.MIN_VALUE,
        -2.5, 3.0, 1.5);
    t("%f %e %g %a %5.1f %+f %(f %05f", Double.NaN, Double.POSITIVE_INFINITY,
        Double.NEGATIVE_INFINITY, Double.NaN, Double.NaN, Double.POSITIVE_INFINITY,
        Double.NEGATIVE_INFINITY, Double.NaN);
    t("%f %.2f %s", 0.1f, 16777216f, 0.1f);
    t("%.3f %,.1f %e %g %.0f", new BigDecimal("2.71828"), new BigDecimal("-1234567.85"),
        new BigDecimal("12345.6789"), new BigDecimal("0.00001234"), new BigDecimal("2.5"));
    t("%s %S %10s|%-10s|%.3s %b %B %b %h %H", "abc", "def", "r", "l", "truncate", true, false, null,
        "hi", new Q());
    t("%c %C %c %c %5c|%-5c|", 'a', 'b', 67, (byte) 68, 'e', 'f');
    t("%s %s %s %s", 1, 2.5f, 3L, 'c');
    t("%2$s %1$s %<s %s %s", "a", "b");
    t("%n%%%5%|%-5%|");
    t("%s %s", (Object) null, null);
    t("%d %f %c %h %x", null, null, null, null, null);
    t("%-8b|%8b|%.2b", true, null, true);
    t("%s|%-10s|%#S|%5.2s", new P(), new P(), new P(), new P());
    t("%s %s", new Q(), new int[0].length);
    t("%d", "s");
    t("%d", 1.5);
    t("%f", 1);
    t("%c", "str");
    t("%c", 0x110000);
    t("%x", 1.0);
    t("%e", 1L);
    t("%s");
    t("%3$s", 1);
    t("%<s", 1);
    t("%q", 1);
    t("%");
    t("%5");
    t("%.f", 1.0);
    t("%-d", 1);
    t("%05", 1);
    t("%0d", 1);
    t("%-05d", 1);
    t("%+ d", 1);
    t("%#d", 1);
    t("%,x", 1);
    t("%.2d", 1);
    t("%.2c", 'a');
    t("%+s", "a");
    t("%#s", "a");
    t("%#b", true);
    t("%#g", 1.0);
    t("%,e", 1.0);
    t("%(a", -1.0);
    t("%--5d", 1);
    t("%5n");
    t("%-n");
    t("%.2n");
    t("%.3%");
    t("%+%");
    t("%-%");
    t("%D", 1);
    t("%0$d", 1);
    t("%99999999999d", 1);
    t("%.99999999999f", 1.0);
    t("%+x", 1);
    t("%(x", 1);
    t("% o", 1);
    t("%-s", "a");
    t("%-c", 'a');
    t("%ty", "s");
    t("%tW", 1L);
    t("%t");
    t("%#ty", 1L);
    t("%.3ty", 1L);
    System.out.println("%d-%s".formatted(3, "x")
        + String.format(Locale.GERMANY, "%,.2f", 1234567.891)
        + String.format(Locale.US, "%,d", 1234567) + String.format((Locale) null, "%,.1f", 1234.5));
    System.out.printf("%s %s%n", 1, 2);
    System.out.printf(Locale.US, "%.2f%n", 3.14159);
    System.out.format("%d%n", 7);
    System.err.printf("%s", "");
    Formatter f = new Formatter();
    f.format("%d", 1).format("-%s", "b");
    System.out.println(f + " " + f.out().getClass().getSimpleName() + f.toString().length());
    StringBuilder sb = new StringBuilder("x");
    Formatter g = new Formatter(sb, Locale.US);
    g.format("%5.1f", 2.25);
    g.flush();
    System.out.println(sb + " " + g.locale());
    g.close();
    try {
      g.format("a");
    } catch (FormatterClosedException e) {
      System.out.println("closed " + (e instanceof IllegalStateException));
    }
    g.close();
    try {
      String.format("%d", "x");
    } catch (IllegalFormatConversionException e) {
      System.out.println(e.getConversion() + " " + e.getArgumentClass().getName());
    }
    try {
      String.format("%z");
    } catch (UnknownFormatConversionException e) {
      System.out.println(e.getConversion());
    }
    try {
      String.format("%-d", 1);
    } catch (IllegalFormatException e) {
      System.out.println(e instanceof MissingFormatWidthException);
    }
    Object[] many = {1, 2, 3};
    System.out.println(String.format("%s%s%s", many) + String.format("%s", "plain", "extra"));
  }
}
