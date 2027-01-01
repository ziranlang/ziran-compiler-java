import java.util.*;
public class InnerTypes {
  static class Pool {
    int made;
    class Item<V> {
      final V value;
      Item(V value) { this.value = value; made++; }
      V get() { return value; }
    }
    class Plain { int n = ++made; }
  }
  public static void main(String[] args) {
    Pool pool = new Pool();
    Pool.Item<Integer> a = pool.new Item<Integer>(7);
    Pool.Item<String> b = pool.new Item<>("text");
    Pool.Item<List<String>> c = pool.new Item<List<String>>(Arrays.asList("x", "y"));
    System.out.println(a.get() + 1);
    System.out.println(b.get().length());
    System.out.println(c.get().size() + " " + c.get().get(1));
    System.out.println(pool.new Plain().n);
    System.out.println(pool.new Item<Integer>(3).get() * 2);
    System.out.println(pool.made);
  }
}
