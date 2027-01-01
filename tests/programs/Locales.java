import java.net.URI;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
public class Locales {
  static Locale field = Locale.GERMANY;
  static String name(Locale l) { return l == null ? "none" : l.getLanguage() + "-" + l.getCountry(); }
  static Locale[] all() { return new Locale[] {Locale.ENGLISH, new Locale("pt", "BR")}; }
  public static void main(String[] args) throws Exception {
    Locale de = new Locale("de", "AT");
    System.out.println(de.getLanguage() + de.getCountry() + de);
    System.out.println(Locale.ENGLISH.getLanguage() + Locale.ROOT + Locale.GERMANY + name(field) + name(all()[1]) + name(null));
    DecimalFormat f = new DecimalFormat("0.00", DecimalFormatSymbols.getInstance(Locale.ROOT));
    System.out.println(f.format(3.14159));
    URI u = new URI("https://a.b/c?d=e");
    System.out.println(u.getHost() + u.getPath());
  }
}
