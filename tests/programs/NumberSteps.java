public class NumberSteps {
  int f = Integer.MAX_VALUE;
  static int g = Integer.MIN_VALUE;
  byte b = 127;
  short s = -32768;
  char c = 65535;
  long l = Long.MAX_VALUE;
  Integer box = Integer.MAX_VALUE;
  static int next(int x) {
    return ++x;
  }
  static int sum(int a, int b) {
    return a + b;
  }
  public static void main(String[] a) {
    int x = Integer.MAX_VALUE;
    int y = x++;
    System.out.println(x + " " + y);
    x = Integer.MAX_VALUE;
    y = ++x;
    System.out.println(x + " " + y);
    x = Integer.MIN_VALUE;
    y = x--;
    System.out.println(x + " " + y);
    x = Integer.MIN_VALUE;
    System.out.println(--x);
    x++;
    System.out.println(x);
    int[] n = {Integer.MAX_VALUE, Integer.MIN_VALUE};
    n[0]++;
    n[1]--;
    System.out.println(n[0] + " " + n[1]);
    System.out.println(n[0]-- + " " + ++n[1] + " " + n[0] + " " + n[1]);
    n[0] += 5;
    n[0] *= 3;
    System.out.println(n[0]);
    int i = 0;
    n[i++]++;
    System.out.println(n[0] + " " + i);
    n[--i] -= 7;
    System.out.println(n[0] + " " + i);
    NumberSteps o = new NumberSteps();
    o.f++;
    g--;
    o.b++;
    o.s--;
    o.c++;
    o.l++;
    o.box++;
    System.out.println(o.f + " " + g + " " + o.b + " " + o.s + " " + (int) o.c + " "
        + o.l + " " + o.box);
    System.out.println(o.f-- + " " + ++g + " " + o.b-- + " " + ++o.s + " " + (int) o.c--
        + " " + o.l-- + " " + --o.box);
    System.out.println(o.f + " " + o.b + " " + (int) o.c + " " + o.l);
    for (int k = Integer.MAX_VALUE - 2; k > 0; k++)
      System.out.print(k + " ");
    System.out.println();
    int c = 0;
    for (int k = Integer.MAX_VALUE - 1; k != 5 && c < 4; k++, c++)
      System.out.print(k + " ");
    System.out.println(next(Integer.MAX_VALUE) + " " + sum(Integer.MAX_VALUE, 1));
    int w = Integer.MAX_VALUE;
    while (w++ > 0) {
    }
    System.out.println(w);
    byte[] bb = {127, -128};
    bb[0]++;
    bb[1]--;
    System.out.println(bb[0] + " " + bb[1]);
    char[] cc = {0};
    cc[0]--;
    System.out.println((int) cc[0]);
    short[] ss = {32767};
    System.out.println(ss[0]++ + " " + ss[0]);
    long[] ll = {Long.MIN_VALUE};
    ll[0]--;
    System.out.println(ll[0]);
    byte q = 127;
    q++;
    System.out.println(q);
    q = 127;
    System.out.println(q++ + " " + q);
    char z = 'a';
    z++;
    System.out.println(z++ + "" + z);
    int[][] m = {{Integer.MAX_VALUE}};
    m[0][0]++;
    System.out.println(m[0][0]);
    x = Integer.MAX_VALUE;
    Runnable r = () -> {
      n[0] = Integer.MAX_VALUE;
      n[0]++;
    };
    r.run();
    System.out.println(n[0]);
    int shift = 1 << 31;
    shift--;
    System.out.println(shift);
    x = Integer.MAX_VALUE;
    x += 1;
    System.out.println(x);
    int h = 0;
    for (char ch : "overflowing text".toCharArray()) {
      h = 31 * h + ch;
    }
    System.out.println(h);
    x = 0;
    do {
      x -= 1 << 30;
    } while (x < 0);
    System.out.println(x);
    x = Integer.MIN_VALUE;
    System.out.println(
        -x + " " + Math.abs(x) + " " + x / -1 + " " + (x - 1) + " " + x * -1);
    double d = Integer.MAX_VALUE;
    d++;
    System.out.println(d);
    float ff = 16777216f;
    ff++;
    System.out.println(ff);
  }
}
