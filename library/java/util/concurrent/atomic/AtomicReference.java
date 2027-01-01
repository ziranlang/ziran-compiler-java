package java.util.concurrent.atomic;

import java.util.function.BinaryOperator;
import java.util.function.UnaryOperator;

/** A reference that changes in one step. */
public class AtomicReference<V> {
  private V value;

  public AtomicReference() {
  }

  public AtomicReference(V value) {
    this.value = value;
  }

  public V get() {
    return value;
  }

  public void set(V next) {
    value = next;
  }

  public void lazySet(V next) {
    value = next;
  }

  public V getAndSet(V next) {
    V old = value;
    value = next;
    return old;
  }

  public boolean compareAndSet(V expected, V next) {
    if (value != expected) return false;
    value = next;
    return true;
  }

  public V getAndUpdate(UnaryOperator<V> change) {
    return getAndSet(change.apply(value));
  }

  public V updateAndGet(UnaryOperator<V> change) {
    value = change.apply(value);
    return value;
  }

  public V getAndAccumulate(V other, BinaryOperator<V> join) {
    return getAndSet(join.apply(value, other));
  }

  public V accumulateAndGet(V other, BinaryOperator<V> join) {
    value = join.apply(value, other);
    return value;
  }

  public String toString() {
    return String.valueOf(value);
  }
}
