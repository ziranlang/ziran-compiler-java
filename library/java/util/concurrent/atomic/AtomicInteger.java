package java.util.concurrent.atomic;

import java.util.function.IntBinaryOperator;
import java.util.function.IntUnaryOperator;

/** A number that changes in one step. Java threads take turns here, so no step is ever split. */
public class AtomicInteger {
  private int value;

  public AtomicInteger() {
  }

  public AtomicInteger(int value) {
    this.value = value;
  }

  public int get() {
    return value;
  }

  public void set(int next) {
    value = next;
  }

  public void lazySet(int next) {
    value = next;
  }

  public int getPlain() {
    return value;
  }

  public void setPlain(int next) {
    value = next;
  }

  public int getAndSet(int next) {
    int old = value;
    value = next;
    return old;
  }

  public boolean compareAndSet(int expected, int next) {
    if (value != expected) return false;
    value = next;
    return true;
  }

  public boolean weakCompareAndSetPlain(int expected, int next) {
    return compareAndSet(expected, next);
  }

  public int getAndAdd(int more) {
    return getAndSet(value + more);
  }

  public int addAndGet(int more) {
    value += more;
    return value;
  }

  public int getAndIncrement() {
    return getAndAdd(1);
  }

  public int getAndDecrement() {
    return getAndAdd(-1);
  }

  public int incrementAndGet() {
    return addAndGet(1);
  }

  public int decrementAndGet() {
    return addAndGet(-1);
  }

  public int getAndUpdate(IntUnaryOperator change) {
    return getAndSet(change.applyAsInt(value));
  }

  public int updateAndGet(IntUnaryOperator change) {
    value = change.applyAsInt(value);
    return value;
  }

  public int getAndAccumulate(int other, IntBinaryOperator join) {
    return getAndSet(join.applyAsInt(value, other));
  }

  public int accumulateAndGet(int other, IntBinaryOperator join) {
    value = join.applyAsInt(value, other);
    return value;
  }

  public int intValue() {
    return (int) value;
  }

  public long longValue() {
    return value;
  }

  public float floatValue() {
    return value;
  }

  public double doubleValue() {
    return value;
  }

  public String toString() {
    return String.valueOf(value);
  }
}
