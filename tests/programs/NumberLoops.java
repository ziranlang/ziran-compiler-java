/** Loops over float, int and double values, whose casts and roundings follow Java. */
public class NumberLoops {
  static final float[] FLOATS = {0f, -0f, 0.1f, -0.3f, 1.5f, -2.5f, 16777216f, 16777218f,
      2147483520f, 2147483648f, -2147483648f, -3e9f, 1e20f, -1e38f, Float.MIN_VALUE, Float.NaN,
      Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY};

  static int casts(float f, int n) {
    int sum = 0;
    for (int i = 0; i < n; i++) sum = sum * 31 + (int) f + (int) (f * i);
    return sum;
  }

  static int doubles(double d, int n) {
    int sum = 7;
    for (int i = 0; i < n; i++) sum ^= (int) (d * i) + (short) d + (byte) (d + i) + (char) d;
    return sum;
  }

  static float mixed(float f, int n) {
    float sum = 0;
    for (int i = 0; i < n; i++) {
      sum = sum * 0.5f + i * 0.25f + f / (i + 1);
      if (sum > 1e6f)
        sum = f;
    }
    return sum;
  }

  /** An int becomes a float before the operation, so large ones lose digits first. */
  static int large(int start, float f, int n) {
    int hash = 0;
    for (int i = 0; i < n; i++) {
      int value = start + i * 7919;
      hash = hash * 31 + Float.floatToIntBits(value * f);
      hash = hash * 31 + Float.floatToIntBits(value + f);
      hash = hash * 31 + Float.floatToIntBits(f - value);
      hash = hash * 31 + Float.floatToIntBits(value / f);
      float sum = f;
      sum += value;
      sum *= value;
      hash += Float.floatToIntBits(sum) + (value > f ? 1 : 0) + (value == (float) value ? 2 : 0);
    }
    return hash;
  }

  static int products(int n) {
    int x = 1;
    for (int i = 0; i < n; i++) x = x * 1103515245 + 12345 - i * i * x;
    return x;
  }

  static int counters(int n) {
    int x = 0;
    float f = 0;
    for (int i = 0; i < n; i++) {
      x += 1.7f;
      x *= 1.01;
      f += x;
      f++;
      if (x > 100000)
        x -= 1e5f;
    }
    return x + Float.floatToIntBits(f);
  }

  public static void main(String[] args) {
    for (int n : new int[] {1, 20, 2000}) {
      for (float f : FLOATS)
        System.out.println(f + " " + casts(f, n) + " " + doubles(f, n) + " " + doubles(f * 3.3, n)
            + " " + mixed(f, n));
      for (float f : new float[] {0.1f, 0.3f, 1.7f, -12345.678f, 1e-9f, 33554432f})
        System.out.println(large(16777217, f, n) + " " + large(-1234567890, f, n));
      System.out.println(products(n) + " " + counters(n));
    }
  }
}
