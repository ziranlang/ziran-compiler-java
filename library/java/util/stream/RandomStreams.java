package java.util.stream;

import java.util.Random;

/** What ints, longs and doubles of java.util.Random give in a program that uses these streams.
 * The number in a name is that of the arguments in the program. */
public class RandomStreams {
  private static long size(long count) {
    if (count < 0) throw new IllegalArgumentException("size must be non-negative");
    return count;
  }

  public static IntStream ints0(Random from) {
    return IntStream.generate(() -> from.nextInt());
  }

  public static IntStream ints1(Random from, long count) {
    return ints0(from).limit(size(count));
  }

  public static IntStream ints2(Random from, int origin, int bound) {
    if (!(origin < bound)) throw new IllegalArgumentException("bound must be greater than origin");
    return IntStream.generate(() -> from.nextInt(origin, bound));
  }

  public static IntStream ints3(Random from, long count, int origin, int bound) {
    size(count);
    return ints2(from, origin, bound).limit(count);
  }

  public static LongStream longs0(Random from) {
    return LongStream.generate(() -> from.nextLong());
  }

  public static LongStream longs1(Random from, long count) {
    return longs0(from).limit(size(count));
  }

  public static LongStream longs2(Random from, long origin, long bound) {
    if (!(origin < bound)) throw new IllegalArgumentException("bound must be greater than origin");
    return LongStream.generate(() -> limited(from, origin, bound));
  }

  public static LongStream longs3(Random from, long count, long origin, long bound) {
    size(count);
    return longs2(from, origin, bound).limit(count);
  }

  public static DoubleStream doubles0(Random from) {
    return DoubleStream.generate(() -> from.nextDouble());
  }

  public static DoubleStream doubles1(Random from, long count) {
    return doubles0(from).limit(size(count));
  }

  public static DoubleStream doubles2(Random from, double origin, double bound) {
    if (!(origin < bound)) throw new IllegalArgumentException("bound must be greater than origin");
    return DoubleStream.generate(() -> limitedDouble(from, origin, bound));
  }

  public static DoubleStream doubles3(Random from, long count, double origin, double bound) {
    size(count);
    return doubles2(from, origin, bound).limit(count);
  }

  /** A number from ORIGIN up to BOUND, drawn as the JDK does. */
  private static long limited(Random from, long origin, long bound) {
    long value = from.nextLong(), size = bound - origin, mask = size - 1;
    if ((size & mask) == 0) return (value & mask) + origin;
    if (size > 0) {
      for (long part = value >>> 1; part + mask - (value = part % size) < 0; part = from.nextLong() >>> 1) {}
      return value + origin;
    }
    while (value < origin || value >= bound) value = from.nextLong();
    return value;
  }

  private static double limitedDouble(Random from, double origin, double bound) {
    double value = from.nextDouble() * (bound - origin) + origin;
    return value >= bound ? Math.nextDown(bound) : value;
  }
}
