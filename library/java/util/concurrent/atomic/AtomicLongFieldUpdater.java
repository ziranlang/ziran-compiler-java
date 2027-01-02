package java.util.concurrent.atomic;

import java.util.function.LongBinaryOperator;
import java.util.function.LongUnaryOperator;

/** Changes one field of any object of a class, which it finds by its name. */
public abstract class AtomicLongFieldUpdater<T> {
  protected AtomicLongFieldUpdater() {}

  private static native long fieldLong(Object owner, String name);

  private static native void fieldPutLong(Object owner, String name, long value);

  private static final class Named<T> extends AtomicLongFieldUpdater<T> {
    private final String name;

    Named(String name) {
      this.name = name;
    }

    public long get(T owner) {
      return fieldLong(owner, name);
    }

    public void set(T owner, long value) {
      fieldPutLong(owner, name, value);
    }
  }

  public static <U> AtomicLongFieldUpdater<U> newUpdater(Class<U> owner, String field) {
    if (owner == null || field == null) throw new NullPointerException();
    return new Named<U>(field);
  }

  public abstract long get(T owner);

  public abstract void set(T owner, long value);

  public void lazySet(T owner, long value) {
    set(owner, value);
  }

  public boolean compareAndSet(T owner, long expected, long value) {
    if (get(owner) != expected) return false;
    set(owner, value);
    return true;
  }

  public boolean weakCompareAndSet(T owner, long expected, long value) {
    return compareAndSet(owner, expected, value);
  }

  public long getAndSet(T owner, long value) {
    long old = get(owner);
    set(owner, value);
    return old;
  }

  public long getAndIncrement(T owner) {
    long old = get(owner);
    set(owner, old + 1);
    return old;
  }

  public long incrementAndGet(T owner) {
    long old = get(owner);
    long next = old + 1;
    set(owner, next);
    return next;
  }

  public long getAndDecrement(T owner) {
    long old = get(owner);
    set(owner, old - 1);
    return old;
  }

  public long decrementAndGet(T owner) {
    long old = get(owner);
    long next = old - 1;
    set(owner, next);
    return next;
  }

  public long getAndAdd(T owner, long count) {
    long old = get(owner);
    set(owner, old + count);
    return old;
  }

  public long addAndGet(T owner, long count) {
    long old = get(owner);
    long next = old + count;
    set(owner, next);
    return next;
  }

  public long getAndUpdate(T owner, LongUnaryOperator change) {
    long old = get(owner);
    set(owner, change.applyAsLong(old));
    return old;
  }

  public long updateAndGet(T owner, LongUnaryOperator change) {
    long old = get(owner);
    long next = change.applyAsLong(old);
    set(owner, next);
    return next;
  }

  public long getAndAccumulate(T owner, long value, LongBinaryOperator change) {
    long old = get(owner);
    set(owner, change.applyAsLong(old, value));
    return old;
  }

  public long accumulateAndGet(T owner, long value, LongBinaryOperator change) {
    long old = get(owner);
    long next = change.applyAsLong(old, value);
    set(owner, next);
    return next;
  }
}
