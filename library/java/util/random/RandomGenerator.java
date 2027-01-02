package java.util.random;

import java.util.Random;
import java.util.SplittableRandom;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import java.util.stream.Stream;

/** What everything that makes random numbers can do with the longs that it gives. */
public interface RandomGenerator {
  long nextLong();

  static RandomGenerator getDefault() {
    return new SplittableRandom();
  }

  static RandomGenerator of(String name) {
    if (name == null) throw new NullPointerException();
    if (name.equals("Random")) return new Random();
    if (name.equals("SplittableRandom")) return new SplittableRandom();
    throw new IllegalArgumentException("No implementation of the random number generator algorithm \""
        + name + "\" is available");
  }

  default boolean isDeprecated() {
    return false;
  }

  default int nextInt() {
    return (int) (nextLong() >>> 32);
  }

  default boolean nextBoolean() {
    return nextInt() < 0;
  }

  default void nextBytes(byte[] bytes) {
    int i = 0;
    int length = bytes.length;
    for (int words = length >> 3; words-- > 0;) {
      long rest = nextLong();
      for (int n = 8; n-- > 0; rest >>>= 8) bytes[i++] = (byte) rest;
    }
    if (i < length) {
      for (long rest = nextLong(); i < length; rest >>>= 8) bytes[i++] = (byte) rest;
    }
  }

  default float nextFloat() {
    return (nextInt() >>> 8) * 0x1.0p-24f;
  }

  default float nextFloat(float bound) {
    if (!(bound > 0 && bound < Float.POSITIVE_INFINITY)) {
      throw new IllegalArgumentException("bound must be finite and positive");
    }
    float value = nextFloat() * bound;
    return value >= bound ? Math.nextDown(bound) : value;
  }

  default float nextFloat(float origin, float bound) {
    if (!(origin < bound && bound - origin < Float.POSITIVE_INFINITY)) {
      throw new IllegalArgumentException("bound must be greater than origin");
    }
    float value = nextFloat() * (bound - origin) + origin;
    return value >= bound ? Math.nextDown(bound) : value;
  }

  default double nextDouble() {
    return (nextLong() >>> 11) * 0x1.0p-53;
  }

  default double nextDouble(double bound) {
    if (!(bound > 0 && bound < Double.POSITIVE_INFINITY)) {
      throw new IllegalArgumentException("bound must be finite and positive");
    }
    double value = nextDouble() * bound;
    return value >= bound ? Math.nextDown(bound) : value;
  }

  default double nextDouble(double origin, double bound) {
    if (!(origin < bound && bound - origin < Double.POSITIVE_INFINITY)) {
      throw new IllegalArgumentException("bound must be greater than origin");
    }
    double value = nextDouble() * (bound - origin) + origin;
    return value >= bound ? Math.nextDown(bound) : value;
  }

  default int nextInt(int bound) {
    if (bound <= 0) throw new IllegalArgumentException("bound must be positive");
    int value = nextInt();
    int mask = bound - 1;
    if ((bound & mask) == 0) return value & mask;
    int read = value >>> 1;
    value = read % bound;
    while (read + mask - value < 0) {
      read = nextInt() >>> 1;
      value = read % bound;
    }
    return value;
  }

  default int nextInt(int origin, int bound) {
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

  default long nextLong(long bound) {
    if (bound <= 0) throw new IllegalArgumentException("bound must be positive");
    long mask = bound - 1;
    long value = nextLong();
    if ((bound & mask) == 0) return value & mask;
    long read = value >>> 1;
    value = read % bound;
    while (read + mask - value < 0) {
      read = nextLong() >>> 1;
      value = read % bound;
    }
    return value;
  }

  default long nextLong(long origin, long bound) {
    if (origin >= bound) throw new IllegalArgumentException("bound must be greater than origin");
    long value = nextLong();
    long range = bound - origin;
    long mask = range - 1;
    if ((range & mask) == 0L) return (value & mask) + origin;
    if (range > 0L) {
      long read = value >>> 1;
      value = read % range;
      while (read + mask - value < 0L) {
        read = nextLong() >>> 1;
        value = read % range;
      }
      return value + origin;
    }
    while (value < origin || value >= bound) value = nextLong();
    return value;
  }

  default double nextGaussian() {
    double a;
    double sum;
    do {
      a = 2 * nextDouble() - 1;
      double b = 2 * nextDouble() - 1;
      sum = a * a + b * b;
    } while (sum >= 1 || sum == 0);
    return a * Math.sqrt(-2 * Math.log(sum) / sum);
  }

  default double nextGaussian(double mean, double deviation) {
    if (deviation < 0.0) {
      throw new IllegalArgumentException("standard deviation must be non-negative");
    }
    return mean + deviation * nextGaussian();
  }

  default double nextExponential() {
    double value = nextDouble();
    return -Math.log(1 - value);
  }

  default IntStream ints() {
    return IntStream.generate(() -> nextInt());
  }

  default IntStream ints(int origin, int bound) {
    $range(origin, bound);
    return IntStream.generate(() -> nextInt(origin, bound));
  }

  default IntStream ints(long count) {
    $count(count);
    return ints().limit(count);
  }

  default IntStream ints(long count, int origin, int bound) {
    $count(count);
    return ints(origin, bound).limit(count);
  }

  default LongStream longs() {
    return LongStream.generate(() -> nextLong());
  }

  default LongStream longs(long origin, long bound) {
    $range(origin, bound);
    return LongStream.generate(() -> nextLong(origin, bound));
  }

  default LongStream longs(long count) {
    $count(count);
    return longs().limit(count);
  }

  default LongStream longs(long count, long origin, long bound) {
    $count(count);
    return longs(origin, bound).limit(count);
  }

  default DoubleStream doubles() {
    return DoubleStream.generate(() -> nextDouble());
  }

  default DoubleStream doubles(double origin, double bound) {
    $range(origin, bound);
    return DoubleStream.generate(() -> nextDouble(origin, bound));
  }

  default DoubleStream doubles(long count) {
    $count(count);
    return doubles().limit(count);
  }

  default DoubleStream doubles(long count, double origin, double bound) {
    $count(count);
    return doubles(origin, bound).limit(count);
  }

  default boolean isStochastic() {
    return false;
  }

  /** Gives other generators, one after the other. */
  interface StreamableGenerator extends RandomGenerator {
    Stream<RandomGenerator> rngs();

    default Stream<RandomGenerator> rngs(long count) {
      $count(count);
      return rngs().limit(count);
    }
  }

  interface SplittableGenerator extends StreamableGenerator {
    SplittableGenerator split();

    SplittableGenerator split(SplittableGenerator source);

    default Stream<SplittableGenerator> splits() {
      return splits(this);
    }

    default Stream<SplittableGenerator> splits(long count) {
      $count(count);
      return splits().limit(count);
    }

    default Stream<SplittableGenerator> splits(SplittableGenerator source) {
      return Stream.generate(() -> split(source));
    }

    default Stream<SplittableGenerator> splits(long count, SplittableGenerator source) {
      $count(count);
      return splits(source).limit(count);
    }

    default Stream<RandomGenerator> rngs() {
      return Stream.generate(() -> (RandomGenerator) split(this));
    }
  }

  interface JumpableGenerator extends StreamableGenerator {
    JumpableGenerator copy();

    void jump();

    double jumpDistance();

    default RandomGenerator copyAndJump() {
      JumpableGenerator before = copy();
      jump();
      return before;
    }

    default Stream<RandomGenerator> jumps() {
      return Stream.generate(() -> copyAndJump());
    }

    default Stream<RandomGenerator> jumps(long count) {
      $count(count);
      return jumps().limit(count);
    }

    default Stream<RandomGenerator> rngs() {
      return jumps();
    }
  }

  interface LeapableGenerator extends JumpableGenerator {
    LeapableGenerator copy();

    void leap();

    double leapDistance();

    default JumpableGenerator copyAndLeap() {
      LeapableGenerator before = copy();
      leap();
      return before;
    }

    default Stream<JumpableGenerator> leaps() {
      return Stream.generate(() -> copyAndLeap());
    }

    default Stream<JumpableGenerator> leaps(long count) {
      $count(count);
      return leaps().limit(count);
    }
  }

  interface ArbitrarilyJumpableGenerator extends LeapableGenerator {
    ArbitrarilyJumpableGenerator copy();

    void jumpPowerOfTwo(int power);

    void jump(double distance);

    default ArbitrarilyJumpableGenerator copyAndJump(double distance) {
      ArbitrarilyJumpableGenerator before = copy();
      jump(distance);
      return before;
    }
  }

  static void $range(double origin, double bound) {
    if (!(origin < bound)) throw new IllegalArgumentException("bound must be greater than origin");
  }

  static void $count(long count) {
    if (count < 0) throw new IllegalArgumentException("size must be non-negative");
  }
}
