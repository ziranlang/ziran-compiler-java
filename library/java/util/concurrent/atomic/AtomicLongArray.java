package java.util.concurrent.atomic;

import java.util.function.LongBinaryOperator;
import java.util.function.LongUnaryOperator;

/** An array of long. Threads take turns, so every step is one piece. */
public class AtomicLongArray {
  private final long[] values;

  public AtomicLongArray(int length) {
    values = new long[length];
  }

  public AtomicLongArray(long[] given) {
    values = new long[given.length];
    for (int i = 0; i < given.length; i++) values[i] = given[i];
  }

  public final int length() {
    return values.length;
  }

  public final long get(int i) {
    if (i < 0 || i >= values.length)
      throw new ArrayIndexOutOfBoundsException("Index " + i + " out of bounds for length " + values.length);
    return values[i];
  }

  public final void set(int i, long next) {
    get(i);
    values[i] = next;
  }

  public final long getAndSet(int i, long next) {
    long old = get(i);
    values[i] = next;
    return old;
  }

  public final boolean compareAndSet(int i, long expected, long next) {
    if (get(i) != expected) return false;
    values[i] = next;
    return true;
  }

  public final long compareAndExchange(int i, long expected, long next) {
    long old = get(i);
    if (old == expected) values[i] = next;
    return old;
  }

  public final long getAndAdd(int i, long more) {
    long old = get(i);
    values[i] = old + more;
    return old;
  }

  public final long addAndGet(int i, long more) {
    long next = get(i) + more;
    values[i] = next;
    return next;
  }

  public final long getAndIncrement(int i) {
    return getAndAdd(i, 1);
  }

  public final long getAndDecrement(int i) {
    return getAndAdd(i, -1);
  }

  public final long incrementAndGet(int i) {
    return addAndGet(i, 1);
  }

  public final long decrementAndGet(int i) {
    return addAndGet(i, -1);
  }

  public final long getAndUpdate(int i, LongUnaryOperator change) {
    for (;;) {
      long old = get(i);
      long next = change.applyAsLong(old);
      if (compareAndSet(i, old, next)) return old;
    }
  }

  public final long updateAndGet(int i, LongUnaryOperator change) {
    for (;;) {
      long old = get(i);
      long next = change.applyAsLong(old);
      if (compareAndSet(i, old, next)) return next;
    }
  }

  public final long getAndAccumulate(int i, long given, LongBinaryOperator join) {
    for (;;) {
      long old = get(i);
      long next = join.applyAsLong(old, given);
      if (compareAndSet(i, old, next)) return old;
    }
  }

  public final long accumulateAndGet(int i, long given, LongBinaryOperator join) {
    for (;;) {
      long old = get(i);
      long next = join.applyAsLong(old, given);
      if (compareAndSet(i, old, next)) return next;
    }
  }

  public final long getPlain(int i) {
    return get(i);
  }

  public final long getOpaque(int i) {
    return get(i);
  }

  public final long getAcquire(int i) {
    return get(i);
  }

  public final void lazySet(int i, long next) {
    set(i, next);
  }

  public final void setPlain(int i, long next) {
    set(i, next);
  }

  public final void setOpaque(int i, long next) {
    set(i, next);
  }

  public final void setRelease(int i, long next) {
    set(i, next);
  }

  public final boolean weakCompareAndSet(int i, long expected, long next) {
    return compareAndSet(i, expected, next);
  }

  public final boolean weakCompareAndSetPlain(int i, long expected, long next) {
    return compareAndSet(i, expected, next);
  }

  public final boolean weakCompareAndSetVolatile(int i, long expected, long next) {
    return compareAndSet(i, expected, next);
  }

  public final boolean weakCompareAndSetAcquire(int i, long expected, long next) {
    return compareAndSet(i, expected, next);
  }

  public final boolean weakCompareAndSetRelease(int i, long expected, long next) {
    return compareAndSet(i, expected, next);
  }

  public final long compareAndExchangeAcquire(int i, long expected, long next) {
    return compareAndExchange(i, expected, next);
  }

  public final long compareAndExchangeRelease(int i, long expected, long next) {
    return compareAndExchange(i, expected, next);
  }

  public String toString() {
    String text = "[";
    for (int i = 0; i < values.length; i++) text += (i > 0 ? ", " : "") + values[i];
    return text + "]";
  }
}
