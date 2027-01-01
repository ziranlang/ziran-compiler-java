package java.util.concurrent.atomic;

import java.util.function.LongBinaryOperator;
import java.util.function.LongUnaryOperator;

/** One long. Threads take turns, so every step is one piece. */
public class AtomicLong {
  private long value;

  public AtomicLong() {
  }

  public AtomicLong(long first) {
    value = first;
  }

  public final long get() {
    return value;
  }

  public final void set(long next) {
    value = next;
  }

  public final long getAndSet(long next) {
    long old = value;
    value = next;
    return old;
  }

  public final boolean compareAndSet(long expected, long next) {
    if (value != expected) return false;
    value = next;
    return true;
  }

  public final long compareAndExchange(long expected, long next) {
    long old = value;
    if (old == expected) value = next;
    return old;
  }

  public final long getAndAdd(long more) {
    long old = value;
    value = old + more;
    return old;
  }

  public final long addAndGet(long more) {
    value = value + more;
    return value;
  }

  public final long getAndIncrement() {
    return getAndAdd(1);
  }

  public final long getAndDecrement() {
    return getAndAdd(-1);
  }

  public final long incrementAndGet() {
    return addAndGet(1);
  }

  public final long decrementAndGet() {
    return addAndGet(-1);
  }

  public final long getAndUpdate(LongUnaryOperator change) {
    for (;;) {
      long old = value;
      long next = change.applyAsLong(old);
      if (compareAndSet(old, next)) return old;
    }
  }

  public final long updateAndGet(LongUnaryOperator change) {
    for (;;) {
      long old = value;
      long next = change.applyAsLong(old);
      if (compareAndSet(old, next)) return next;
    }
  }

  public final long getAndAccumulate(long given, LongBinaryOperator join) {
    for (;;) {
      long old = value;
      long next = join.applyAsLong(old, given);
      if (compareAndSet(old, next)) return old;
    }
  }

  public final long accumulateAndGet(long given, LongBinaryOperator join) {
    for (;;) {
      long old = value;
      long next = join.applyAsLong(old, given);
      if (compareAndSet(old, next)) return next;
    }
  }

  public int intValue() {
    return (int) value;
  }

  public long longValue() {
    return value;
  }

  public float floatValue() {
    return (float) value;
  }

  public double doubleValue() {
    return (double) value;
  }

  public final long getPlain() {
    return get();
  }

  public final long getOpaque() {
    return get();
  }

  public final long getAcquire() {
    return get();
  }

  public final void lazySet(long next) {
    set(next);
  }

  public final void setPlain(long next) {
    set(next);
  }

  public final void setOpaque(long next) {
    set(next);
  }

  public final void setRelease(long next) {
    set(next);
  }

  public final boolean weakCompareAndSet(long expected, long next) {
    return compareAndSet(expected, next);
  }

  public final boolean weakCompareAndSetPlain(long expected, long next) {
    return compareAndSet(expected, next);
  }

  public final boolean weakCompareAndSetVolatile(long expected, long next) {
    return compareAndSet(expected, next);
  }

  public final boolean weakCompareAndSetAcquire(long expected, long next) {
    return compareAndSet(expected, next);
  }

  public final boolean weakCompareAndSetRelease(long expected, long next) {
    return compareAndSet(expected, next);
  }

  public final long compareAndExchangeAcquire(long expected, long next) {
    return compareAndExchange(expected, next);
  }

  public final long compareAndExchangeRelease(long expected, long next) {
    return compareAndExchange(expected, next);
  }

  public String toString() {
    return String.valueOf(value);
  }
}
