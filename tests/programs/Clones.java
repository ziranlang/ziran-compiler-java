public class Clones implements Runnable, Cloneable {
  int x = 3;
  public void run() {
  }
  static class B implements java.io.Serializable, Cloneable {
    int[] d = {1};
    public B clone() {
      try {
        B b = (B) super.clone();
        b.d = d.clone();
        return b;
      } catch (CloneNotSupportedException e) {
        throw new RuntimeException(e);
      }
    }
  }
  public static void main(String[] a) throws Exception {
    Clones q = new Clones();
    q.x = 5;
    Clones c = (Clones) q.clone();
    c.x++;
    System.out.println(q.x + " " + c.x);
    B b = new B();
    B d = b.clone();
    d.d[0] = 7;
    System.out.println(b.d[0] + " " + d.d[0]);
    Object o = b;
    System.out.println(o instanceof Cloneable);
  }
}
