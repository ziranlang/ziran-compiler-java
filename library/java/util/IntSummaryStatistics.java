package java.util;

import java.util.function.IntConsumer;

/** The count, sum, minimum, maximum and average of numbers. */
public class IntSummaryStatistics implements IntConsumer {
  private long count;
  private long sum;
  private int min = Integer.MAX_VALUE;
  private int max = Integer.MIN_VALUE;

  public IntSummaryStatistics() {}

  public IntSummaryStatistics(long count, int min, int max, long sum) {
    if (count < 0) throw new IllegalArgumentException("Negative count value");
    if (count == 0) return;
    if (min > max) throw new IllegalArgumentException("Minimum greater than maximum");
    this.count = count;
    this.sum = sum;
    this.min = min;
    this.max = max;
  }

  public void accept(int value) {
    count++;
    sum += value;
    min = Math.min(min, value);
    max = Math.max(max, value);
  }

  public void combine(IntSummaryStatistics other) {
    count += other.count;
    sum += other.sum;
    min = Math.min(min, other.min);
    max = Math.max(max, other.max);
  }

  public long getCount() {
    return count;
  }

  public long getSum() {
    return sum;
  }

  public int getMin() {
    return min;
  }

  public int getMax() {
    return max;
  }

  public double getAverage() {
    return count > 0 ? (double) sum / count : 0;
  }

  public String toString() {
    return String.format("IntSummaryStatistics{count=%d, sum=%d, min=%d, average=%f, max=%d}",
        count, sum, min, getAverage(), max);
  }
}
