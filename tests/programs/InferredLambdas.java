public class InferredLambdas {
  interface Cm<T> {
    int cmp(T a, T b);
  }
  interface Key<T> {
    int key(T t);
  }
  static <T> Cm<T> by(Key<T> k) { return (a, b) -> k.key(a) - k.key(b); }
  static int run(Cm<String> c) { return c.cmp("a", "bbb"); }
  public static void main(String[] s) {
    System.out.println(by((String t) -> t.length()).cmp("a", "bb"));
    System.out.println(run(by(t -> t.length())));
    System.out.println(run(by((String t) -> t.length())));
    System.out.println(run(by(String::length)));
    Cm<String> c = by(t -> t.length());
    System.out.println(c.cmp("abc", ""));
  }
}
