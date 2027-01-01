package java.util;

import java.util.function.LongConsumer;

/** The count, sum, minimum, maximum and average of numbers. */
public class LongSummaryStatistics implements LongConsumer {
  private long count;
  private long sum;
  private long min;
  private long max;

  public LongSummaryStatistics() {}

  public LongSummaryStatistics(long count, long min, long max, long sum) {
    if (count < 0) throw new IllegalArgumentException("Negative count value");
    if (count == 0) return;
    if (min > max) throw new IllegalArgumentException("Minimum greater than maximum");
    this.count = count;
    this.sum = sum;
    this.min = min;
    this.max = max;
  }

  public void accept(long value) {
    min = count == 0 ? value : Math.min(min, value);
    max = count == 0 ? value : Math.max(max, value);
    count++;
    sum += value;
  }

  public void combine(LongSummaryStatistics other) {
    if (other.count == 0) return;
    min = count == 0 ? other.min : Math.min(min, other.min);
    max = count == 0 ? other.max : Math.max(max, other.max);
    count += other.count;
    sum += other.sum;
  }

  public long getCount() {
    return count;
  }

  public long getSum() {
    return sum;
  }

  public long getMin() {
    return count == 0 ? Long.MAX_VALUE : min;
  }

  public long getMax() {
    return count == 0 ? Long.MIN_VALUE : max;
  }

  public double getAverage() {
    return count > 0 ? (double) sum / count : 0;
  }

  public String toString() {
    return String.format("LongSummaryStatistics{count=%d, sum=%d, min=%d, average=%f, max=%d}",
        count, sum, getMin(), getAverage(), getMax());
  }
}
