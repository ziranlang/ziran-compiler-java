import java.util.*;
public class SuperObjects {
  static class Plain {
    int n;
    Plain(int n) { this.n = n; }
    @Override public boolean equals(Object o) { return super.equals(o) || (o instanceof Plain && ((Plain) o).n == n); }
    @Override public int hashCode() { return super.hashCode() == System.identityHashCode(this) ? n : -1; }
    @Override public String toString() { String s = super.toString(); return s.substring(0, s.indexOf('@')) + "#" + n; }
  }
  static class Sub extends Plain {
    Sub(int n) { super(n); }
    @Override public String toString() { return "sub " + super.toString() + super.hashCode(); }
  }
  enum Color { RED { @Override public String toString() { return "r" + super.toString(); } }, BLUE }
  public static void main(String[] args) {
    Plain a = new Plain(4), b = new Plain(4), c = new Plain(5);
    System.out.println(a.equals(b) + " " + a.equals(c) + " " + a.equals(a) + " " + a.hashCode() + " " + a);
    System.out.println(new Sub(7));
    System.out.println(new Object() { @Override public String toString() { return super.toString().contains("@") + "!"; } });
    Set<Plain> set = new HashSet<>(Arrays.asList(a, b, c));
    System.out.println(set.size());
    System.out.println(Color.RED + " " + Color.BLUE);
  }
}
