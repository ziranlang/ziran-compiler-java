package java.util.stream;

import java.util.Iterator;
import java.util.PrimitiveIterator;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;
import java.util.function.LongConsumer;
import java.util.function.Supplier;

public final class StreamSupport {
  private StreamSupport() {}

  public static <T> Stream<T> stream(Spliterator<T> from, boolean parallel) {
    if (from == null) throw new NullPointerException();
    return new Stream<T>(Spliterators.iterator(from), null);
  }

  public static <T> Stream<T> stream(Supplier<Spliterator<T>> from, int flags, boolean parallel) {
    return new Stream<T>(Spliterators.iterator(from.get()), null);
  }

  public static IntStream intStream(Spliterator.OfInt from, boolean parallel) {
    return new IntStream(Spliterators.iterator(from), null);
  }

  public static IntStream intStream(Supplier<Spliterator.OfInt> from, int flags, boolean parallel) {
    return new IntStream(Spliterators.iterator(from.get()), null);
  }

  public static LongStream longStream(Spliterator.OfLong from, boolean parallel) {
    return new LongStream(Spliterators.iterator(from), null);
  }

  public static LongStream longStream(Supplier<Spliterator.OfLong> from, int flags, boolean parallel) {
    return new LongStream(Spliterators.iterator(from.get()), null);
  }

  public static DoubleStream doubleStream(Spliterator.OfDouble from, boolean parallel) {
    return new DoubleStream(Spliterators.iterator(from), null);
  }

  public static DoubleStream doubleStream(Supplier<Spliterator.OfDouble> from, int flags, boolean parallel) {
    return new DoubleStream(Spliterators.iterator(from.get()), null);
  }

  private static final int FIXED =
      Spliterator.ORDERED | Spliterator.IMMUTABLE | Spliterator.SIZED | Spliterator.SUBSIZED;

  /** More numbers than these do not become an array only to be split. */
  private static final int MOST = 65536;
  private static final int SORTED = Spliterator.DISTINCT | Spliterator.SORTED | Spliterator.NONNULL;

  /* What spliterator() of a stream gives, which the compiler calls here. */
  public static <T> Spliterator<T> $all(Stream<T> stream) {
    Iterator<T> from = stream.iterator();
    if (stream.origin != null) return Spliterators.$of(stream.origin);
    if (stream.size < 0) return Spliterators.spliteratorUnknownSize(from, Spliterator.ORDERED);
    Object[] values = new Object[(int) stream.size];
    for (int i = 0; i < values.length; i++) values[i] = from.next();
    return Spliterators.spliterator(values, FIXED);
  }

  public static <T, S> Spliterator<T> $allBase(BaseStream<T, S> stream) {
    return Spliterators.spliteratorUnknownSize(stream.iterator(), Spliterator.ORDERED);
  }

  public static Spliterator.OfInt $allInt(IntStream stream) {
    long size = stream.size;
    PrimitiveIterator.OfInt from = stream.iterator();
    int flags = stream.rises ? FIXED | SORTED : FIXED;
    if (size >= 0 && size <= MOST) {
      int[] values = new int[(int) size];
      for (int i = 0; i < values.length; i++) values[i] = from.nextInt();
      return Spliterators.spliterator(values, flags);
    }
    return new Spliterators.AbstractIntSpliterator(
        size < 0 ? Long.MAX_VALUE : size, size < 0 ? Spliterator.ORDERED : flags) {
      public boolean tryAdvance(IntConsumer action) {
        if (!from.hasNext()) return false;
        action.accept(from.nextInt());
        return true;
      }
    };
  }

  public static Spliterator.OfLong $allLong(LongStream stream) {
    long size = stream.size;
    PrimitiveIterator.OfLong from = stream.iterator();
    int flags = stream.rises ? FIXED | SORTED : FIXED;
    if (size >= 0 && size <= MOST) {
      long[] values = new long[(int) size];
      for (int i = 0; i < values.length; i++) values[i] = from.nextLong();
      return Spliterators.spliterator(values, flags);
    }
    return new Spliterators.AbstractLongSpliterator(
        size < 0 ? Long.MAX_VALUE : size, size < 0 ? Spliterator.ORDERED : flags) {
      public boolean tryAdvance(LongConsumer action) {
        if (!from.hasNext()) return false;
        action.accept(from.nextLong());
        return true;
      }
    };
  }

  public static Spliterator.OfDouble $allDouble(DoubleStream stream) {
    long size = stream.size;
    PrimitiveIterator.OfDouble from = stream.iterator();
    int flags = FIXED;
    if (size >= 0 && size <= MOST) {
      double[] values = new double[(int) size];
      for (int i = 0; i < values.length; i++) values[i] = from.nextDouble();
      return Spliterators.spliterator(values, flags);
    }
    return new Spliterators.AbstractDoubleSpliterator(
        size < 0 ? Long.MAX_VALUE : size, size < 0 ? Spliterator.ORDERED : flags) {
      public boolean tryAdvance(DoubleConsumer action) {
        if (!from.hasNext()) return false;
        action.accept(from.nextDouble());
        return true;
      }
    };
  }
}
