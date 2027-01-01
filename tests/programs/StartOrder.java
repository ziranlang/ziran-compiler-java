import java.util.Comparator;
public class StartOrder {
  static String log = "";
  static abstract class Shape {
    final String kind;
    int n = 2;
    Shape(String k) {
      kind = k;
      setup(n);
    }
    abstract void setup(int n);
  }
  static class Square extends Shape {
    int side = 5;
    final int HP = 9;
    String t;
    {
      log += "[init " + side + "]";
    }
    Square() {
      super("sq");
      log += "ctor" + side + t;
    }
    void setup(int n) {
      log += "setup" + n + side + HP + kind;
      side = 77;
      t = "set";
    }
  }
  static class Big extends Square {
    float[] f = {1, 2};
    void setup(int n) {
      super.setup(n + 1);
      log += "big" + (f == null);
    }
  }
  class Inner {
    int v = make();
    Inner() {
      v += make();
    }
    int make() {
      return base + 1;
    }
  }
  class Inner2 extends Inner {
    int w = 4;
    int make() {
      return base + 10 + w;
    }
  }
  int base = 100;
  static class Two {
    String s = "";
    Two() {
      this("d");
      s += "!";
    }
    Two(String a) {
      s += name() + a;
    }
    Two(int a) {
      s += name() + a;
    }
    String name() {
      return "two";
    }
  }
  static class Three extends Two {
    Three(int a) {
      super(a);
    }
    Three() {}
    String name() {
      return "three";
    }
  }
  static class Gen<T> {
    T v;
    Gen(T v) {
      this.v = pick(v);
    }
    T pick(T v) {
      return v;
    }
  }
  public static void main(String[] args) {
    Square s = new Square();
    System.out.println(log + s.side + s.t);
    log = "";
    Big b = new Big();
    System.out.println(log + b.side + b.f.length);
    log = "";
    StartOrder m = new StartOrder();
    Inner i = m.new Inner();
    Inner2 k = m.new Inner2();
    System.out.println(i.v + " " + k.v + " " + k.w);
    System.out.println(
        new Two().s + new Two("x").s + new Two(3).s + new Three(4).s + new Three().s);
    final int q = 6;
    Shape a = new Shape("anon") {
      int z = 3;
      void setup(int n) {
        log += "anon" + n + z + q;
      }
    };
    System.out.println(log + a.kind + a.n);
    Two t = new Two(8) {
      String name() {
        return "other";
      }
    };
    System.out.println(t.s);
    System.out.println(new Gen<String>("g").v + new Gen<Integer>(5) {
      Integer pick(Integer v) {
        return v * 2;
      }
    }.v);
  }
}
