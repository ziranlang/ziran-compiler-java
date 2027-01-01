package java.util.concurrent.atomic;

import java.util.function.BinaryOperator;
import java.util.function.UnaryOperator;

/** One reference. Threads take turns, so every step is one piece. */
public class AtomicReference<V> {
  private V value;

  public AtomicReference() {
  }

  public AtomicReference(V first) {
    value = first;
  }

  public final V get() {
    return value;
  }

  public final void set(V next) {
    value = next;
  }

  public final V getAndSet(V next) {
    V old = value;
    value = next;
    return old;
  }

  public final boolean compareAndSet(V expected, V next) {
    if (value != expected) return false;
    value = next;
    return true;
  }

  public final V compareAndExchange(V expected, V next) {
    V old = value;
    if (old == expected) value = next;
    return old;
  }

  public final V getAndUpdate(UnaryOperator<V> change) {
    for (;;) {
      V old = value;
      V next = change.apply(old);
      if (compareAndSet(old, next)) return old;
    }
  }

  public final V updateAndGet(UnaryOperator<V> change) {
    for (;;) {
      V old = value;
      V next = change.apply(old);
      if (compareAndSet(old, next)) return next;
    }
  }

  public final V getAndAccumulate(V given, BinaryOperator<V> join) {
    for (;;) {
      V old = value;
      V next = join.apply(old, given);
      if (compareAndSet(old, next)) return old;
    }
  }

  public final V accumulateAndGet(V given, BinaryOperator<V> join) {
    for (;;) {
      V old = value;
      V next = join.apply(old, given);
      if (compareAndSet(old, next)) return next;
    }
  }

  public final V getPlain() {
    return get();
  }

  public final V getOpaque() {
    return get();
  }

  public final V getAcquire() {
    return get();
  }

  public final void lazySet(V next) {
    set(next);
  }

  public final void setPlain(V next) {
    set(next);
  }

  public final void setOpaque(V next) {
    set(next);
  }

  public final void setRelease(V next) {
    set(next);
  }

  public final boolean weakCompareAndSet(V expected, V next) {
    return compareAndSet(expected, next);
  }

  public final boolean weakCompareAndSetPlain(V expected, V next) {
    return compareAndSet(expected, next);
  }

  public final boolean weakCompareAndSetVolatile(V expected, V next) {
    return compareAndSet(expected, next);
  }

  public final boolean weakCompareAndSetAcquire(V expected, V next) {
    return compareAndSet(expected, next);
  }

  public final boolean weakCompareAndSetRelease(V expected, V next) {
    return compareAndSet(expected, next);
  }

  public final V compareAndExchangeAcquire(V expected, V next) {
    return compareAndExchange(expected, next);
  }

  public final V compareAndExchangeRelease(V expected, V next) {
    return compareAndExchange(expected, next);
  }

  public String toString() {
    return String.valueOf(value);
  }
}
