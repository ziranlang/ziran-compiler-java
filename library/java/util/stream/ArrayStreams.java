package java.util.stream;

/** What java.util.Arrays.stream gives in a program that uses these streams. */
public class ArrayStreams {
  private static void check(int length, int from, int to) {
    if (from > to) {
      throw new ArrayIndexOutOfBoundsException("origin(" + from + ") > fence(" + to + ")");
    }
    if (from < 0 || to > length) {
      throw new ArrayIndexOutOfBoundsException("Array index out of range: " + (from < 0 ? from : to));
    }
  }

  public static <T> Stream<T> stream(T[] values) {
    return IntStream.range(0, values.length).mapToObj(i -> values[i]);
  }

  public static <T> Stream<T> stream(T[] values, int from, int to) {
    check(values.length, from, to);
    return IntStream.range(from, to).mapToObj(i -> values[i]);
  }

  public static IntStream stream(int[] values) {
    return IntStream.range(0, values.length).map(i -> values[i]);
  }

  public static IntStream stream(int[] values, int from, int to) {
    check(values.length, from, to);
    return IntStream.range(from, to).map(i -> values[i]);
  }

  public static LongStream stream(long[] values) {
    return IntStream.range(0, values.length).mapToLong(i -> values[i]);
  }

  public static LongStream stream(long[] values, int from, int to) {
    check(values.length, from, to);
    return IntStream.range(from, to).mapToLong(i -> values[i]);
  }

  public static DoubleStream stream(double[] values) {
    return IntStream.range(0, values.length).mapToDouble(i -> values[i]);
  }

  public static DoubleStream stream(double[] values, int from, int to) {
    check(values.length, from, to);
    return IntStream.range(from, to).mapToDouble(i -> values[i]);
  }
}
