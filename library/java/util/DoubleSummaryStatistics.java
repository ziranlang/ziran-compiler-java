package java.util;

import java.util.function.DoubleConsumer;

/** The count, sum, minimum, maximum and average of numbers. Sums keep their rounding error,
 * as in the JDK. */
public class DoubleSummaryStatistics implements DoubleConsumer {
  private long count;
  private double sum;
  private double lost;
  private double plain;
  private double min = Double.POSITIVE_INFINITY;
  private double max = Double.NEGATIVE_INFINITY;

  public DoubleSummaryStatistics() {}

  public DoubleSummaryStatistics(long count, double min, double max, double sum) {
    if (count < 0) throw new IllegalArgumentException("Negative count value");
    if (count == 0) return;
    if (min > max) throw new IllegalArgumentException("Minimum greater than maximum");
    this.count = count;
    this.sum = sum;
    this.min = min;
    this.max = max;
  }

  public void accept(double value) {
    count++;
    plain += value;
    add(value);
    min = Math.min(min, value);
    max = Math.max(max, value);
  }

  private void add(double value) {
    double part = value - lost;
    double next = sum + part;
    lost = next - sum - part;
    sum = next;
  }

  public void combine(DoubleSummaryStatistics other) {
    count += other.count;
    plain += other.plain;
    add(other.sum);
    add(-other.lost);
    min = Math.min(min, other.min);
    max = Math.max(max, other.max);
  }

  public long getCount() {
    return count;
  }

  public double getSum() {
    double exact = sum - lost;
    return Double.isNaN(exact) && Double.isInfinite(plain) ? plain : exact;
  }

  public double getMin() {
    return min;
  }

  public double getMax() {
    return max;
  }

  public double getAverage() {
    return count > 0 ? getSum() / count : 0;
  }

  public String toString() {
    return String.format("DoubleSummaryStatistics{count=%d, sum=%f, min=%f, average=%f, max=%f}",
        count, getSum(), min, getAverage(), max);
  }
}
