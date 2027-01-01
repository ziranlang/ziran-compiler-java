package java.util.concurrent.atomic;

import java.util.function.BinaryOperator;
import java.util.function.UnaryOperator;

/** An array of references. Threads take turns, so every step is one piece. */
public class AtomicReferenceArray<E> {
  private final Object[] values;

  public AtomicReferenceArray(int length) {
    values = new Object[length];
  }

  public AtomicReferenceArray(E[] given) {
    values = new Object[given.length];
    for (int i = 0; i < given.length; i++) values[i] = given[i];
  }

  public final int length() {
    return values.length;
  }

  public final E get(int i) {
    if (i < 0 || i >= values.length)
      throw new ArrayIndexOutOfBoundsException("Index " + i + " out of bounds for length " + values.length);
    return (E) values[i];
  }

  public final void set(int i, E next) {
    get(i);
    values[i] = next;
  }

  public final E getAndSet(int i, E next) {
    E old = get(i);
    values[i] = next;
    return old;
  }

  public final boolean compareAndSet(int i, E expected, E next) {
    if (get(i) != expected) return false;
    values[i] = next;
    return true;
  }

  public final E compareAndExchange(int i, E expected, E next) {
    E old = get(i);
    if (old == expected) values[i] = next;
    return old;
  }

  public final E getAndUpdate(int i, UnaryOperator<E> change) {
    for (;;) {
      E old = get(i);
      E next = change.apply(old);
      if (compareAndSet(i, old, next)) return old;
    }
  }

  public final E updateAndGet(int i, UnaryOperator<E> change) {
    for (;;) {
      E old = get(i);
      E next = change.apply(old);
      if (compareAndSet(i, old, next)) return next;
    }
  }

  public final E getAndAccumulate(int i, E given, BinaryOperator<E> join) {
    for (;;) {
      E old = get(i);
      E next = join.apply(old, given);
      if (compareAndSet(i, old, next)) return old;
    }
  }

  public final E accumulateAndGet(int i, E given, BinaryOperator<E> join) {
    for (;;) {
      E old = get(i);
      E next = join.apply(old, given);
      if (compareAndSet(i, old, next)) return next;
    }
  }

  public final E getPlain(int i) {
    return get(i);
  }

  public final E getOpaque(int i) {
    return get(i);
  }

  public final E getAcquire(int i) {
    return get(i);
  }

  public final void lazySet(int i, E next) {
    set(i, next);
  }

  public final void setPlain(int i, E next) {
    set(i, next);
  }

  public final void setOpaque(int i, E next) {
    set(i, next);
  }

  public final void setRelease(int i, E next) {
    set(i, next);
  }

  public final boolean weakCompareAndSet(int i, E expected, E next) {
    return compareAndSet(i, expected, next);
  }

  public final boolean weakCompareAndSetPlain(int i, E expected, E next) {
    return compareAndSet(i, expected, next);
  }

  public final boolean weakCompareAndSetVolatile(int i, E expected, E next) {
    return compareAndSet(i, expected, next);
  }

  public final boolean weakCompareAndSetAcquire(int i, E expected, E next) {
    return compareAndSet(i, expected, next);
  }

  public final boolean weakCompareAndSetRelease(int i, E expected, E next) {
    return compareAndSet(i, expected, next);
  }

  public final E compareAndExchangeAcquire(int i, E expected, E next) {
    return compareAndExchange(i, expected, next);
  }

  public final E compareAndExchangeRelease(int i, E expected, E next) {
    return compareAndExchange(i, expected, next);
  }

  public String toString() {
    String text = "[";
    for (int i = 0; i < values.length; i++) text += (i > 0 ? ", " : "") + values[i];
    return text + "]";
  }
}
