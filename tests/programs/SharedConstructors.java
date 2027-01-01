public class SharedConstructors {
  final String a, b;
  final int n;
  SharedConstructors(String b, int n) {
    this(null, b, n);
  }
  SharedConstructors(String a, String b, int n) {
    this.a = a;
    this.b = b;
    this.n = n;
  }
  public static void main(String[] x) {
    int k = x.length;
    String name = "";
    SharedConstructors q = new SharedConstructors(null, k < 0 ? null : "java.base", 3);
    System.out.println(q.a + q.b);
    SharedConstructors r =
        new SharedConstructors(k < 0 ? "p" : null, name.isEmpty() ? "lambda" : name, 4);
    System.out.println(r.a + r.b);
  }
}
