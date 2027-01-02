import java.util.*;
import java.util.function.*;
public class NumberIterators {
  static class Count implements PrimitiveIterator.OfInt {
    int at;
    public boolean hasNext() {
      return at < 4;
    }
    public int nextInt() {
      return at++;
    }
  }
  static class D implements PrimitiveIterator.OfDouble {
    int at;
    public boolean hasNext() {
      return at < 3;
    }
    public double nextDouble() {
      return at++ / 2.0;
    }
  }
  public static void main(String[] a) {
    Count c = new Count();
    System.out.println(c.next() + c.nextInt());
    c.forEachRemaining((int x) -> System.out.print(x + ";"));
    D d = new D();
    System.out.println(d.next() + "" + d.nextDouble());
    d.forEachRemaining((double x) -> System.out.println(x));
    Iterator<Integer> i = new Count();
    while (i.hasNext())
      System.out.print(i.next());
    System.out.println();
  }
}
