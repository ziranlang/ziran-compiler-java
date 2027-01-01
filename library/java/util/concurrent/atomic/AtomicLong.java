package java.util.concurrent.atomic;

import java.util.function.LongBinaryOperator;
import java.util.function.LongUnaryOperator;

/** A number that changes in one step. Java threads take turns here, so no step is ever split. */
public class AtomicLong {
  private long value;

  public AtomicLong() {
  }

  public AtomicLong(long value) {
    this.value = value;
  }

  public long get() {
    return value;
  }

  public void set(long next) {
    value = next;
  }

  public void lazySet(long next) {
    value = next;
  }

  public long getPlain() {
    return value;
  }

  public void setPlain(long next) {
    value = next;
  }

  public long getAndSet(long next) {
    long old = value;
    value = next;
    return old;
  }

  public boolean compareAndSet(long expected, long next) {
    if (value != expected) return false;
    value = next;
    return true;
  }

  public boolean weakCompareAndSetPlain(long expected, long next) {
    return compareAndSet(expected, next);
  }

  public long getAndAdd(long more) {
    return getAndSet(value + more);
  }

  public long addAndGet(long more) {
    value += more;
    return value;
  }

  public long getAndIncrement() {
    return getAndAdd(1);
  }

  public long getAndDecrement() {
    return getAndAdd(-1);
  }

  public long incrementAndGet() {
    return addAndGet(1);
  }

  public long decrementAndGet() {
    return addAndGet(-1);
  }

  public long getAndUpdate(LongUnaryOperator change) {
    return getAndSet(change.applyAsLong(value));
  }

  public long updateAndGet(LongUnaryOperator change) {
    value = change.applyAsLong(value);
    return value;
  }

  public long getAndAccumulate(long other, LongBinaryOperator join) {
    return getAndSet(join.applyAsLong(value, other));
  }

  public long accumulateAndGet(long other, LongBinaryOperator join) {
    value = join.applyAsLong(value, other);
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
