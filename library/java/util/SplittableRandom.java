package java.util;

import java.util.random.RandomGenerator;

/** A generator that gives others like it, which have their own numbers. */
public final class SplittableRandom implements RandomGenerator.SplittableGenerator {
  private static final long GOLDEN = 0x9e3779b97f4a7c15L;
  private static long start = System.nanoTime() * 31 + System.currentTimeMillis();

  private long seed;
  private final long step;

  private SplittableRandom(long seed, long step) {
    this.seed = seed;
    this.step = step;
  }

  public SplittableRandom(long seed) {
    this(seed, GOLDEN);
  }

  public SplittableRandom() {
    this(mixed(start += GOLDEN), stepOf(start += GOLDEN));
  }

  private static long mixed(long z) {
    z = (z ^ z >>> 30) * 0xbf58476d1ce4e5b9L;
    z = (z ^ z >>> 27) * 0x94d049bb133111ebL;
    return z ^ z >>> 31;
  }

  private static long stepOf(long z) {
    z = (z ^ z >>> 33) * 0xff51afd7ed558ccdL;
    z = (z ^ z >>> 33) * 0xc4ceb9fe1a85ec53L;
    z = (z ^ z >>> 33) | 1L;
    return Long.bitCount(z ^ z >>> 1) < 24 ? z ^ 0xaaaaaaaaaaaaaaaaL : z;
  }

  public SplittableRandom split() {
    return new SplittableRandom(nextLong(), stepOf(seed += step));
  }

  public SplittableRandom split(RandomGenerator.SplittableGenerator source) {
    return new SplittableRandom(source.nextLong(), stepOf(source.nextLong()));
  }

  public int nextInt() {
    long z = seed += step;
    z = (z ^ z >>> 33) * 0x62a9d9ed799705f5L;
    return (int) ((z ^ z >>> 28) * 0xcb24d0a5c88c35b3L >>> 32);
  }

  public long nextLong() {
    return mixed(seed += step);
  }
}
