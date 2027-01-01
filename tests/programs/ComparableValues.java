public class ComparableValues {
  static class P implements Comparable<P> {
    int v;
    P(int v) {
      this.v = v;
    }
    public int compareTo(P o) {
      return v - o.v;
    }
  }
  static <T extends Comparable<T>> T max(T a, T b) {
    return a.compareTo(b) > 0 ? a : b;
  }
  public static void main(String[] args) {
    System.out.println(max(new P(3), new P(5)).v + max("a", "b") + max(4, 2)
        + "x".compareTo("yy") + Integer.valueOf(3).compareTo(4));
    Comparable<String> c = "q";
    System.out.println(c.compareTo("r"));
    Object o = new P(4);
    System.out.println(((P) o).compareTo(new P(1)));
  }
}
