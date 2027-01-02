public class LongSums {
  public static void main(String[] a) {
    long x = 0, y = 1;
    for (int i = 0; i < 90; i++) {
      long z = x + y;
      x = y;
      y = z;
    }
    System.out.println(x);
    long s = 0;
    for (int i = 0; i < 3000000; i++)
      s += i;
    System.out.println(s);
  }
}
