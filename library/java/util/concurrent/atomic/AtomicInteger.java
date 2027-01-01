package java.util.concurrent.atomic;

import java.util.function.IntBinaryOperator;
import java.util.function.IntUnaryOperator;

/** One int. Threads take turns, so every step is one piece. */
public class AtomicInteger {
  private int value;

  public AtomicInteger() {
  }

  public AtomicInteger(int first) {
    value = first;
  }

  public final int get() {
    return value;
  }

  public final void set(int next) {
    value = next;
  }

  public final int getAndSet(int next) {
    int old = value;
    value = next;
    return old;
  }

  public final boolean compareAndSet(int expected, int next) {
    if (value != expected) return false;
    value = next;
    return true;
  }

  public final int compareAndExchange(int expected, int next) {
    int old = value;
    if (old == expected) value = next;
    return old;
  }

  public final int getAndAdd(int more) {
    int old = value;
    value = old + more;
    return old;
  }

  public final int addAndGet(int more) {
    value = value + more;
    return value;
  }

  public final int getAndIncrement() {
    return getAndAdd(1);
  }

  public final int getAndDecrement() {
    return getAndAdd(-1);
  }

  public final int incrementAndGet() {
    return addAndGet(1);
  }

  public final int decrementAndGet() {
    return addAndGet(-1);
  }

  public final int getAndUpdate(IntUnaryOperator change) {
    for (;;) {
      int old = value;
      int next = change.applyAsInt(old);
      if (compareAndSet(old, next)) return old;
    }
  }

  public final int updateAndGet(IntUnaryOperator change) {
    for (;;) {
      int old = value;
      int next = change.applyAsInt(old);
      if (compareAndSet(old, next)) return next;
    }
  }

  public final int getAndAccumulate(int given, IntBinaryOperator join) {
    for (;;) {
      int old = value;
      int next = join.applyAsInt(old, given);
      if (compareAndSet(old, next)) return old;
    }
  }

  public final int accumulateAndGet(int given, IntBinaryOperator join) {
    for (;;) {
      int old = value;
      int next = join.applyAsInt(old, given);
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

  public final int getPlain() {
    return get();
  }

  public final int getOpaque() {
    return get();
  }

  public final int getAcquire() {
    return get();
  }

  public final void lazySet(int next) {
    set(next);
  }

  public final void setPlain(int next) {
    set(next);
  }

  public final void setOpaque(int next) {
    set(next);
  }

  public final void setRelease(int next) {
    set(next);
  }

  public final boolean weakCompareAndSet(int expected, int next) {
    return compareAndSet(expected, next);
  }

  public final boolean weakCompareAndSetPlain(int expected, int next) {
    return compareAndSet(expected, next);
  }

  public final boolean weakCompareAndSetVolatile(int expected, int next) {
    return compareAndSet(expected, next);
  }

  public final boolean weakCompareAndSetAcquire(int expected, int next) {
    return compareAndSet(expected, next);
  }

  public final boolean weakCompareAndSetRelease(int expected, int next) {
    return compareAndSet(expected, next);
  }

  public final int compareAndExchangeAcquire(int expected, int next) {
    return compareAndExchange(expected, next);
  }

  public final int compareAndExchangeRelease(int expected, int next) {
    return compareAndExchange(expected, next);
  }

  public String toString() {
    return String.valueOf(value);
  }
}
