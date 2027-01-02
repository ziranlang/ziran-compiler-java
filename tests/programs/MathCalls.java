/** Every method of Math for the kinds of numbers it takes, and the bits of float and double. */
public class MathCalls {
  interface Ints {
    long run(int a, int b);
  }

  static final int[] INTS = {0, 1, -1, 7, -7, 3, 16777217, 2147483647, -2147483648, -2147483647};
  static final float[] FLOATS = {0f, -0f, 0.5f, -0.5f, 1.5f, 2.5f, -2.5f, 0.49999997f, 8388609f,
      1e-45f, 1.17549435e-38f, 3e38f, -3e9f, 2147483648f, Float.NaN, Float.POSITIVE_INFINITY,
      Float.NEGATIVE_INFINITY};
  static final double[] DOUBLES = {0, -0.0, 0.5, -1.5, 2.5, 0.49999999999999994, 4503599627370497.0,
      4.9e-324, 2.2250738585072014E-308, 1e300, -1e19, 9.3e18, Double.NaN, Double.POSITIVE_INFINITY,
      Double.NEGATIVE_INFINITY};

  static void ints(String name, Ints f) {
    StringBuilder line = new StringBuilder(name);
    for (int a : INTS)
      for (int b : new int[] {1, -1, 3, -4, 0, 2147483647}) {
        line.append(' ');
        try {
          line.append(f.run(a, b));
        } catch (ArithmeticException e) {
          line.append(e.getMessage().replace(' ', '_'));
        }
      }
    System.out.println(line);
  }

  public static void main(String[] args) {
    ints("abs", (a, b) -> Math.abs(a));
    ints("min", (a, b) -> Math.min(a, b));
    ints("max", (a, b) -> Math.max(a, b));
    ints("absExact", (a, b) -> Math.absExact(a));
    ints("increment", (a, b) -> Math.incrementExact(a));
    ints("decrement", (a, b) -> Math.decrementExact(a));
    ints("negate", (a, b) -> Math.negateExact(a));
    ints("add", (a, b) -> Math.addExact(a, b));
    ints("subtract", (a, b) -> Math.subtractExact(a, b));
    ints("multiply", (a, b) -> Math.multiplyExact(a, b));
    ints("divide", (a, b) -> Math.divideExact(a, b));
    ints("floorDiv", (a, b) -> Math.floorDiv(a, b));
    ints("floorMod", (a, b) -> Math.floorMod(a, b));
    ints("ceilDiv", (a, b) -> Math.ceilDiv(a, b));
    ints("ceilMod", (a, b) -> Math.ceilMod(a, b));
    ints("floorDivExact", (a, b) -> Math.floorDivExact(a, b));
    ints("ceilDivExact", (a, b) -> Math.ceilDivExact(a, b));
    ints("toIntExact", (a, b) -> Math.toIntExact((long) a + b));
    ints("clamp", (a, b) -> Math.clamp(a, -5, 1000));
    for (float a : FLOATS) {
      System.out.println(a + " " + Math.abs(a) + " " + Math.round(a) + " " + Math.signum(a) + " "
          + Math.ulp(a) + " " + Math.nextUp(a) + " " + Math.nextDown(a) + " " + Math.getExponent(a)
          + " " + Math.scalb(a, 3) + " " + Math.nextAfter(a, 1.0) + " " + Math.copySign(a, -1f)
          + " " + Float.floatToIntBits(a) + " " + Float.floatToRawIntBits(a) + " "
          + Float.intBitsToFloat(Float.floatToIntBits(a) + 1) + " " + Float.toHexString(a) + " "
          + Float.float16ToFloat(Float.floatToFloat16(a)));
      for (float b : new float[] {0f, -0f, 2f, Float.NaN})
        System.out.print(Math.min(a, b) + " " + Math.max(a, b) + " " + Math.max(a, 3) + " ");
      System.out.println(
          (float) Math.sqrt(a) + " " + (float) Math.sin(a) + " " + (float) Math.atan2(a, 2));
    }
    for (double a : DOUBLES) {
      System.out.println(a + " " + Math.abs(a) + " " + Math.round(a) + " " + Math.rint(a) + " "
          + Math.floor(a) + " " + Math.ceil(a) + " " + Math.signum(a) + " " + Math.ulp(a) + " "
          + Math.nextUp(a) + " " + Math.nextDown(a) + " " + Math.getExponent(a) + " "
          + Math.scalb(a, -3) + " " + Math.sqrt(a) + " " + Math.toRadians(a) + " "
          + Math.toDegrees(a) + " " + Math.IEEEremainder(a, 0.7) + " " + Double.toHexString(a) + " "
          + Double.doubleToLongBits(a) + " "
          + Double.longBitsToDouble(Double.doubleToLongBits(a) ^ 1L));
      for (double b : new double[] {0, -0.0, 2, Double.NaN})
        System.out.print(Math.min(a, b) + " " + Math.max(a, b) + " ");
      System.out.println();
    }
    try {
      Math.clamp(1.0, 3.0, 2.5);
    } catch (IllegalArgumentException e) {
      System.out.println(e.getMessage());
    }
    try {
      Math.clamp(1f, 3f, Float.NaN);
    } catch (IllegalArgumentException e) {
      System.out.println(e.getMessage());
    }
    System.out.println(Math.clamp(5.5f, 1f, 2f) + " " + Math.clamp(5L, 1, 3) + " " + Math.abs(-5L)
        + " " + Math.max(5L, 7) + " " + Math.max('a', 3) + " " + Math.abs((short) -3) + " "
        + Math.max(16777217, 1f) + " " + Math.abs((byte) -128) + " " + Math.pow(2, 10) + " "
        + Math.hypot(3, 4) + " " + Math.cbrt(27) + " " + Math.multiplyHigh(1L << 62, 12L) + " "
        + Math.multiplyFull(2147483647, 2147483647) + " " + StrictMath.sqrt(16));
  }
}
