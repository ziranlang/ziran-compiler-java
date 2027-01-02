package java.util;

import java.util.random.RandomGenerator;

/** The generator of the JDK: 48 bits of state, here in two halves of 24 bits. */
public class Random implements RandomGenerator {
  private int high;
  private int low;
  private double kept;
  private boolean hasKept;

  public Random() {
    setSeed(System.nanoTime() + System.currentTimeMillis() * 31);
  }

  public Random(long seed) {
    setSeed(seed);
  }

  public void setSeed(long seed) {
    long part = seed % 16777216;
    if (part < 0) part += 16777216;
    long rest = ((seed - part) / 16777216) % 16777216;
    if (rest < 0) rest += 16777216;
    low = (int) part ^ 0xECE66D;
    high = (int) rest ^ 0x5DE;
    hasKept = false;
  }

  protected int next(int bits) {
    long small = (long) low * 0xECE66D + 11;
    long part = small % 16777216;
    long large = (long) high * 0xECE66D + (long) low * 0x5DE + (small - part) / 16777216;
    low = (int) part;
    high = (int) (large % 16777216);
    return (high << 8 | low >>> 16) >> (32 - bits) & (bits == 32 ? -1 : (1 << bits) - 1);
  }

  public int nextInt() {
    return next(32);
  }

  public int nextInt(int bound) {
    if (bound <= 0) throw new IllegalArgumentException("bound must be positive");
    int value = next(31);
    int mask = bound - 1;
    if ((bound & mask) == 0) return value >> (31 - Integer.numberOfTrailingZeros(bound));
    int read = value;
    value = read % bound;
    while (read - value + mask < 0) {
      read = next(31);
      value = read % bound;
    }
    return value;
  }

  public int nextInt(int origin, int bound) {
    if (origin >= bound) throw new IllegalArgumentException("bound must be greater than origin");
    int value = nextInt();
    int range = bound - origin;
    int mask = range - 1;
    if ((range & mask) == 0) return (value & mask) + origin;
    if (range > 0) {
      int read = value >>> 1;
      value = read % range;
      while (read + mask - value < 0) {
        read = nextInt() >>> 1;
        value = read % range;
      }
      return value + origin;
    }
    while (value < origin || value >= bound) value = nextInt();
    return value;
  }

  public long nextLong() {
    long upper = next(32);
    return upper * 4294967296L + next(32);
  }

  public boolean nextBoolean() {
    return next(1) != 0;
  }

  public float nextFloat() {
    return next(24) / 16777216f;
  }

  public double nextDouble() {
    double upper = next(26);
    return (upper * 134217728.0 + next(27)) / 9007199254740992.0;
  }

  public double nextGaussian() {
    if (hasKept) {
      hasKept = false;
      return kept;
    }
    double a;
    double b;
    double sum;
    do {
      a = 2 * nextDouble() - 1;
      b = 2 * nextDouble() - 1;
      sum = a * a + b * b;
    } while (sum >= 1 || sum == 0);
    double scale = Math.sqrt(-2 * Math.log(sum) / sum);
    kept = b * scale;
    hasKept = true;
    return a * scale;
  }

  public void nextBytes(byte[] out) {
    int i = 0;
    while (i < out.length) {
      int bits = nextInt();
      for (int n = Math.min(out.length - i, 4); n > 0; n--) {
        out[i++] = (byte) bits;
        bits >>= 8;
      }
    }
  }
}
