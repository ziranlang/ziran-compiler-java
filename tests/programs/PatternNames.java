import java.util.*;
/** Variables of patterns with the same name, and ones that the rest of a block uses. */
public class PatternNames {
  record Point(int x, int y) {}
  static String name(Object o) {
    if (o instanceof Integer v) return "int " + v;
    if (o instanceof String v) return "text " + v.length();
    if (!(o instanceof List<?> v)) return "other";
    int size = v.size();
    return "list " + size + v;
  }
  static int sum(Object... all) {
    int sum = 0;
    for (Object o : all) {
      if (o instanceof Integer i) sum += i;
      if (o instanceof Float i) sum += Math.round(i * 10);
      else if (o instanceof Double i && i > 0) sum += i.intValue() * 100;
      boolean big = o instanceof Long l && l > 5;
      if (big) sum += 1000;
    }
    return sum;
  }
  @Override public boolean equals(Object o) { if (this == o) return true; if (!(o instanceof PatternNames s)) return false; return s.hashCode() == hashCode(); }
  @Override public int hashCode() { return 7; }
  public static void main(String[] args) {
    System.out.println(name(4) + " " + name("four") + " " + name(2.5) + " " + name(List.of(1, 2)));
    System.out.println(sum(1, 2f, 3.0, 9L, "x", -1.0) + " " + new PatternNames().equals(new PatternNames()) + new PatternNames().equals(3));
    Object p = new Point(3, 4);
    if (p instanceof Point q) System.out.println(q.x() + q.y());
    if (p instanceof Point q && q.x() > 2) { System.out.println(q); }
    while (!(p instanceof String q)) { p = "end"; }
    System.out.println(q.length());
    Object n = 5;
    String text = n instanceof Integer k ? "whole " + (k + 1) : n instanceof Float k ? "real " + k : "none";
    System.out.println(text);
  }
}
