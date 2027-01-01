import java.util.*;
public class OwnStreams {
  static abstract class In {
    abstract int read();
    int read(byte[] b) {
      return read(b, 0, b.length);
    }
    int read(byte[] b, int o, int n) {
      int i = 0;
      for (; i < n; i++) {
        int c = read();
        if (c < 0)
          return i == 0 ? -1 : i;
        b[o + i] = (byte) c;
      }
      return i;
    }
  }
  static class Three extends In {
    int k = 198;
    int read() {
      return k > 202 ? -1 : k++;
    }
  }
  static class Whole extends Three {
    @Override
    int read(byte[] b, int o, int n) {
      System.out.println("n" + n);
      return super.read(b, o, n);
    }
  }
  public static void main(String[] a) {
    byte[] b = new byte[3];
    In in = new Whole();
    System.out.println(in.read() + " " + in.read(b) + Arrays.toString(b)
        + in.read(b, 1, 2) + Arrays.toString(b));
  }
}
