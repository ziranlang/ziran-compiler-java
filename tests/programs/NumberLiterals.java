public class NumberLiterals {
  static double d() {
    return (5L >>> 1) * 0x1.0p-53;
  }
  static float f() {
    return 7 * 0x1.8p2f;
  }
  static final double MIN = 0x0.0000000000001p-1022, MAX = 0x1.fffffffffffffP+1023;
  static final float FM = 0x1.fffffeP+127f;
  public static void main(String[] a) {
    long r = -5;
    for (int n = 3; n-- > 0; r >>>= 8)
      System.out.println(r);
    System.out.println(d() + " " + f() + " " + 0x.8p1 + " " + 0xFp-2 + " " + 0X1P3 + " "
        + -0x1.921fb54442d18p1 + " " + 0x1_0.1p0d);
    System.out.println(MIN + " " + MAX + " " + FM + " " + 0x0p5 + " "
        + 0x1.00000000000008p0 + " " + 0x1.000000000000081p0 + " "
        + 0x123456789abcdef01234p-3 + " " + 0x10 + 0xFFL);
  }
}
