import java.util.*;
import java.util.regex.*;
import java.net.*;
public class LibraryNames {
  static String n(Object o) {
    return o.getClass().getName();
  }
  public static void main(String[] x) throws Exception {
    Appendable a = new StringBuilder("q");
    CharSequence c = new StringBuffer("w");
    System.out.println(n(a) + " " + n(c) + " " + a.getClass().getSimpleName() + " "
        + (a.getClass() == StringBuilder.class));
    System.out.println(n(new StringJoiner(",")) + " " + n(new StringTokenizer("a b")) + " "
        + n(Pattern.compile("a")) + " " + n(Pattern.compile("a").matcher("a")) + " " + n(Locale.US)
        + " " + n(Currency.getInstance("EUR")));
    System.out.println(n(Optional.of(1)) + " " + n(OptionalInt.of(1)) + " "
        + n(new URI("http://a/b")) + " " + n(new URL("http://a/b")));
    try {
      throw new MissingResourceException("m", "C", "k");
    } catch (MissingResourceException e) {
      System.out.println(
          e.getClassName() + e.getKey() + e.getMessage() + (e instanceof RuntimeException));
    }
    try {
      throw new IllformedLocaleException("bad", 3);
    } catch (IllformedLocaleException e) {
      System.out.println(e.getErrorIndex() + e.getMessage() + n(e));
    }
    System.out.println(new IllformedLocaleException().getMessage()
        + new IllformedLocaleException("a").getErrorIndex());
  }
}
