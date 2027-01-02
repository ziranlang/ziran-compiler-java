package java.util.concurrent.atomic;

import java.util.function.BinaryOperator;
import java.util.function.UnaryOperator;

/** Changes one field of any object of a class, which it finds by its name. */
public abstract class AtomicReferenceFieldUpdater<T, V> {
  protected AtomicReferenceFieldUpdater() {}

  private static native Object fieldAny(Object owner, String name);

  private static native void fieldPutAny(Object owner, String name, Object value);

  private static final class Named<T, V> extends AtomicReferenceFieldUpdater<T, V> {
    private final String name;

    Named(String name) {
      this.name = name;
    }

    public V get(T owner) {
      return (V) fieldAny(owner, name);
    }

    public void set(T owner, V value) {
      fieldPutAny(owner, name, value);
    }
  }

  public static <U, W> AtomicReferenceFieldUpdater<U, W> newUpdater(Class<U> owner, Class<W> kind, String field) {
    if (owner == null || field == null) throw new NullPointerException();
    return new Named<U, W>(field);
  }

  public abstract V get(T owner);

  public abstract void set(T owner, V value);

  public void lazySet(T owner, V value) {
    set(owner, value);
  }

  public boolean compareAndSet(T owner, V expected, V value) {
    if (get(owner) != expected) return false;
    set(owner, value);
    return true;
  }

  public boolean weakCompareAndSet(T owner, V expected, V value) {
    return compareAndSet(owner, expected, value);
  }

  public V getAndSet(T owner, V value) {
    V old = get(owner);
    set(owner, value);
    return old;
  }

  public V getAndUpdate(T owner, UnaryOperator<V> change) {
    V old = get(owner);
    set(owner, change.apply(old));
    return old;
  }

  public V updateAndGet(T owner, UnaryOperator<V> change) {
    V old = get(owner);
    V next = change.apply(old);
    set(owner, next);
    return next;
  }

  public V getAndAccumulate(T owner, V value, BinaryOperator<V> change) {
    V old = get(owner);
    set(owner, change.apply(old, value));
    return old;
  }

  public V accumulateAndGet(T owner, V value, BinaryOperator<V> change) {
    V old = get(owner);
    V next = change.apply(old, value);
    set(owner, next);
    return next;
  }
}
