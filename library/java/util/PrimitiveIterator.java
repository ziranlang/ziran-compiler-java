package java.util;

import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;
import java.util.function.LongConsumer;

public interface PrimitiveIterator<T, C> extends Iterator<T> {
  interface OfInt extends PrimitiveIterator<Integer, IntConsumer> {
    int nextInt();

    default Integer next() {
      return nextInt();
    }

    default void forEachRemaining(IntConsumer action) {
      if (action == null) throw new NullPointerException();
      while (hasNext()) action.accept(nextInt());
    }
  }

  interface OfLong extends PrimitiveIterator<Long, LongConsumer> {
    long nextLong();

    default Long next() {
      return nextLong();
    }

    default void forEachRemaining(LongConsumer action) {
      if (action == null) throw new NullPointerException();
      while (hasNext()) action.accept(nextLong());
    }
  }

  interface OfDouble extends PrimitiveIterator<Double, DoubleConsumer> {
    double nextDouble();

    default Double next() {
      return nextDouble();
    }

    default void forEachRemaining(DoubleConsumer action) {
      if (action == null) throw new NullPointerException();
      while (hasNext()) action.accept(nextDouble());
    }
  }
}
