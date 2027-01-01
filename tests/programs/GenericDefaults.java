public class GenericDefaults {
  interface Op {
    int f(int x);
    default Op twice() { return x -> f(f(x)); }
    static Op add(int n) { return x -> x + n; }
  }
  interface Cm<T> {
    int cmp(T a, T b);
    default Cm<T> rev() { return (a, b) -> cmp(b, a); }
    static <T> Cm<T> by(Key<T> k) { return (a, b) -> k.key(a) - k.key(b); }
  }
  interface Key<T> {
    int key(T t);
  }
  static int run(Cm<String> c) { return c.rev().cmp("a", "bbb"); }
  public static void main(String[] s) {
    Op o = x -> x * 3;
    System.out.println(o.twice().f(2) + " " + Op.add(4).twice().f(1));
    Cm<String> c = (a, b) -> a.length() - b.length();
    System.out.println(c.rev().cmp("a", "bb"));
    System.out.println(
        run(Cm.by((String t) -> t.length())) + " " + Cm.by((String t) -> t.length()).rev().cmp("a", "bb"));
    Cm<String> d = new Cm<String>() {
      public int cmp(String a, String b) { return 7; }
    };
    System.out.println(d.rev().cmp("", ""));
    Cm<String> e = String::compareTo;
    System.out.println(e.rev().cmp("a", "b"));
  }
}
