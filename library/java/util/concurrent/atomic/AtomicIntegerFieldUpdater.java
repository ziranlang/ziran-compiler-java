package java.util.concurrent.atomic;

import java.util.function.IntBinaryOperator;
import java.util.function.IntUnaryOperator;

/** Changes one field of any object of a class, which it finds by its name. */
public abstract class AtomicIntegerFieldUpdater<T> {
  protected AtomicIntegerFieldUpdater() {}

  private static native int fieldInt(Object owner, String name);

  private static native void fieldPutInt(Object owner, String name, int value);

  private static final class Named<T> extends AtomicIntegerFieldUpdater<T> {
    private final String name;

    Named(String name) {
      this.name = name;
    }

    public int get(T owner) {
      return fieldInt(owner, name);
    }

    public void set(T owner, int value) {
      fieldPutInt(owner, name, value);
    }
  }

  public static <U> AtomicIntegerFieldUpdater<U> newUpdater(Class<U> owner, String field) {
    if (owner == null || field == null) throw new NullPointerException();
    return new Named<U>(field);
  }

  public abstract int get(T owner);

  public abstract void set(T owner, int value);

  public void lazySet(T owner, int value) {
    set(owner, value);
  }

  public boolean compareAndSet(T owner, int expected, int value) {
    if (get(owner) != expected) return false;
    set(owner, value);
    return true;
  }

  public boolean weakCompareAndSet(T owner, int expected, int value) {
    return compareAndSet(owner, expected, value);
  }

  public int getAndSet(T owner, int value) {
    int old = get(owner);
    set(owner, value);
    return old;
  }

  public int getAndIncrement(T owner) {
    int old = get(owner);
    set(owner, old + 1);
    return old;
  }

  public int incrementAndGet(T owner) {
    int old = get(owner);
    int next = old + 1;
    set(owner, next);
    return next;
  }

  public int getAndDecrement(T owner) {
    int old = get(owner);
    set(owner, old - 1);
    return old;
  }

  public int decrementAndGet(T owner) {
    int old = get(owner);
    int next = old - 1;
    set(owner, next);
    return next;
  }

  public int getAndAdd(T owner, int count) {
    int old = get(owner);
    set(owner, old + count);
    return old;
  }

  public int addAndGet(T owner, int count) {
    int old = get(owner);
    int next = old + count;
    set(owner, next);
    return next;
  }

  public int getAndUpdate(T owner, IntUnaryOperator change) {
    int old = get(owner);
    set(owner, change.applyAsInt(old));
    return old;
  }

  public int updateAndGet(T owner, IntUnaryOperator change) {
    int old = get(owner);
    int next = change.applyAsInt(old);
    set(owner, next);
    return next;
  }

  public int getAndAccumulate(T owner, int value, IntBinaryOperator change) {
    int old = get(owner);
    set(owner, change.applyAsInt(old, value));
    return old;
  }

  public int accumulateAndGet(T owner, int value, IntBinaryOperator change) {
    int old = get(owner);
    int next = change.applyAsInt(old, value);
    set(owner, next);
    return next;
  }
}
