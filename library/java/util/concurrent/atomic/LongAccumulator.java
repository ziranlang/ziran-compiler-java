package java.util.concurrent.atomic;

import java.util.function.LongBinaryOperator;

/** A value that many threads join their values into. */
public class LongAccumulator {
  private final LongBinaryOperator join;
  private final long identity;
  private long value;

  public LongAccumulator(LongBinaryOperator join, long identity) {
    if (join == null) throw new NullPointerException();
    this.join = join;
    this.identity = identity;
    value = identity;
  }

  public void accumulate(long given) {
    value = join.applyAsLong(value, given);
  }

  public long get() {
    return value;
  }

  public void reset() {
    value = identity;
  }

  public long getThenReset() {
    long old = value;
    value = identity;
    return old;
  }

  public int intValue() {
    return (int) value;
  }

  public long longValue() {
    return (long) value;
  }

  public float floatValue() {
    return (float) value;
  }

  public double doubleValue() {
    return (double) value;
  }

  public String toString() {
    return String.valueOf(value);
  }
}
