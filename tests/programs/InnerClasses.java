class Base {
  int q = 3;
  Base() {
    q++;
  }
}
class Dot extends Base {
  String n;
  Dot() {
    n = "dot" + q;
  }
}
public class InnerClasses {
  int of = 8;
  class In {
    int v = of + 1;
    int g() {
      return v + of;
    }
  }
  class In2 extends Base {
    int v = of + 1;
    In2(int k) {
      v += k;
    }
  }
  void go() {
    System.out.println(new In().g() + " " + new In2(3).v);
  }
  public static void main(String[] args) {
    System.out.println(new Dot().n);
    new InnerClasses().go();
  }
}
