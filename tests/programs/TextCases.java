import java.util.Locale;
public class TextCases {
  public static void main(String[] a) {
    String s = "HeLLo";
    System.out.println(s.toLowerCase(Locale.ROOT) + s.toUpperCase(Locale.ENGLISH)
        + s.toLowerCase(Locale.getDefault()));
    String n = null;
    try {
      System.out.println(n.length());
    } catch (NullPointerException e) {
      System.out.println("npe");
    }
    try {
      System.out.println(n.isEmpty());
    } catch (NullPointerException e) {
      System.out.println("npe");
    }
  }
}
