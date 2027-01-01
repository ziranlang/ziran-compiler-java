package java.util.concurrent.atomic;

import java.util.function.DoubleBinaryOperator;

/** A value that many threads join their values into. */
public class DoubleAccumulator {
  private final DoubleBinaryOperator join;
  private final double identity;
  private double value;

  public DoubleAccumulator(DoubleBinaryOperator join, double identity) {
    if (join == null) throw new NullPointerException();
    this.join = join;
    this.identity = identity;
    value = identity;
  }

  public void accumulate(double given) {
    value = join.applyAsDouble(value, given);
  }

  public double get() {
    return value;
  }

  public void reset() {
    value = identity;
  }

  public double getThenReset() {
    double old = value;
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
