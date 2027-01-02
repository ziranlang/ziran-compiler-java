package java.util;

import java.util.Comparator;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;
import java.util.function.LongConsumer;

/** Walks the elements of something, and can give a part of them away. */
public interface Spliterator<T> {
  int ORDERED = 0x10, DISTINCT = 0x1, SORTED = 0x4, SIZED = 0x40, NONNULL = 0x100;
  int IMMUTABLE = 0x400, CONCURRENT = 0x1000, SUBSIZED = 0x4000;

  boolean tryAdvance(Consumer<T> action);

  default void forEachRemaining(Consumer<T> action) {
    while (tryAdvance(action)) {
    }
  }

  Spliterator<T> trySplit();

  long estimateSize();

  default long getExactSizeIfKnown() {
    return (characteristics() & SIZED) == 0 ? -1L : estimateSize();
  }

  int characteristics();

  default boolean hasCharacteristics(int wanted) {
    return (characteristics() & wanted) == wanted;
  }

  default Comparator<T> getComparator() {
    throw new IllegalStateException();
  }

  interface OfPrimitive<T, C, S> extends Spliterator<T> {}

  interface OfInt extends OfPrimitive<Integer, IntConsumer, OfInt> {
    boolean tryAdvance(IntConsumer action);

    default void forEachRemaining(IntConsumer action) {
      while (tryAdvance(action)) {
      }
    }

    OfInt trySplit();
  }

  interface OfLong extends OfPrimitive<Long, LongConsumer, OfLong> {
    boolean tryAdvance(LongConsumer action);

    default void forEachRemaining(LongConsumer action) {
      while (tryAdvance(action)) {
      }
    }

    OfLong trySplit();
  }

  interface OfDouble extends OfPrimitive<Double, DoubleConsumer, OfDouble> {
    boolean tryAdvance(DoubleConsumer action);

    default void forEachRemaining(DoubleConsumer action) {
      while (tryAdvance(action)) {
      }
    }

    OfDouble trySplit();
  }
}
