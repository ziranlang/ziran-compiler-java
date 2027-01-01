package java.util;

import java.util.function.LongConsumer;

/** The count, sum, minimum, maximum and average of numbers. */
public class LongSummaryStatistics implements LongConsumer {
  private long count;
  private long sum;
  private long min = (long) 9223372036854775807.0;
  private long max = (long) -9223372036854775808.0;

  public void accept(long value) {
    count++;
    sum += value;
    min = Math.min(min, value);
    max = Math.max(max, value);
  }

  public void combine(LongSummaryStatistics other) {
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

  public long getMin() {
    return min;
  }

  public long getMax() {
    return max;
  }

  public double getAverage() {
    return count > 0 ? (double) sum / count : 0;
  }

  public String toString() {
    return String.format("LongSummaryStatistics{count=%d, sum=%d, min=%d, average=%f, max=%d}",
        count, sum, min, getAverage(), max);
  }
}
