package java.util.concurrent.atomic;

import java.util.function.IntBinaryOperator;
import java.util.function.IntUnaryOperator;

/** An array of int. Threads take turns, so every step is one piece. */
public class AtomicIntegerArray {
  private final int[] values;

  public AtomicIntegerArray(int length) {
    values = new int[length];
  }

  public AtomicIntegerArray(int[] given) {
    values = new int[given.length];
    for (int i = 0; i < given.length; i++) values[i] = given[i];
  }

  public final int length() {
    return values.length;
  }

  public final int get(int i) {
    if (i < 0 || i >= values.length)
      throw new ArrayIndexOutOfBoundsException("Index " + i + " out of bounds for length " + values.length);
    return values[i];
  }

  public final void set(int i, int next) {
    get(i);
    values[i] = next;
  }

  public final int getAndSet(int i, int next) {
    int old = get(i);
    values[i] = next;
    return old;
  }

  public final boolean compareAndSet(int i, int expected, int next) {
    if (get(i) != expected) return false;
    values[i] = next;
    return true;
  }

  public final int compareAndExchange(int i, int expected, int next) {
    int old = get(i);
    if (old == expected) values[i] = next;
    return old;
  }

  public final int getAndAdd(int i, int more) {
    int old = get(i);
    values[i] = old + more;
    return old;
  }

  public final int addAndGet(int i, int more) {
    int next = get(i) + more;
    values[i] = next;
    return next;
  }

  public final int getAndIncrement(int i) {
    return getAndAdd(i, 1);
  }

  public final int getAndDecrement(int i) {
    return getAndAdd(i, -1);
  }

  public final int incrementAndGet(int i) {
    return addAndGet(i, 1);
  }

  public final int decrementAndGet(int i) {
    return addAndGet(i, -1);
  }

  public final int getAndUpdate(int i, IntUnaryOperator change) {
    for (;;) {
      int old = get(i);
      int next = change.applyAsInt(old);
      if (compareAndSet(i, old, next)) return old;
    }
  }

  public final int updateAndGet(int i, IntUnaryOperator change) {
    for (;;) {
      int old = get(i);
      int next = change.applyAsInt(old);
      if (compareAndSet(i, old, next)) return next;
    }
  }

  public final int getAndAccumulate(int i, int given, IntBinaryOperator join) {
    for (;;) {
      int old = get(i);
      int next = join.applyAsInt(old, given);
      if (compareAndSet(i, old, next)) return old;
    }
  }

  public final int accumulateAndGet(int i, int given, IntBinaryOperator join) {
    for (;;) {
      int old = get(i);
      int next = join.applyAsInt(old, given);
      if (compareAndSet(i, old, next)) return next;
    }
  }

  public final int getPlain(int i) {
    return get(i);
  }

  public final int getOpaque(int i) {
    return get(i);
  }

  public final int getAcquire(int i) {
    return get(i);
  }

  public final void lazySet(int i, int next) {
    set(i, next);
  }

  public final void setPlain(int i, int next) {
    set(i, next);
  }

  public final void setOpaque(int i, int next) {
    set(i, next);
  }

  public final void setRelease(int i, int next) {
    set(i, next);
  }

  public final boolean weakCompareAndSet(int i, int expected, int next) {
    return compareAndSet(i, expected, next);
  }

  public final boolean weakCompareAndSetPlain(int i, int expected, int next) {
    return compareAndSet(i, expected, next);
  }

  public final boolean weakCompareAndSetVolatile(int i, int expected, int next) {
    return compareAndSet(i, expected, next);
  }

  public final boolean weakCompareAndSetAcquire(int i, int expected, int next) {
    return compareAndSet(i, expected, next);
  }

  public final boolean weakCompareAndSetRelease(int i, int expected, int next) {
    return compareAndSet(i, expected, next);
  }

  public final int compareAndExchangeAcquire(int i, int expected, int next) {
    return compareAndExchange(i, expected, next);
  }

  public final int compareAndExchangeRelease(int i, int expected, int next) {
    return compareAndExchange(i, expected, next);
  }

  public String toString() {
    String text = "[";
    for (int i = 0; i < values.length; i++) text += (i > 0 ? ", " : "") + values[i];
    return text + "]";
  }
}
