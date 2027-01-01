package java.util.concurrent.atomic;

/** A sum that many threads add to. Threads take turns, so one value is enough. */
public class LongAdder {
  private long sum;

  public void add(long more) {
    sum = sum + more;
  }

  public void increment() {
    add(1);
  }

  public void decrement() {
    add(-1);
  }

  public long sum() {
    return sum;
  }

  public void reset() {
    sum = 0;
  }

  public long sumThenReset() {
    long old = sum;
    sum = 0;
    return old;
  }

  public int intValue() {
    return (int) sum;
  }

  public long longValue() {
    return (long) sum;
  }

  public float floatValue() {
    return (float) sum;
  }

  public double doubleValue() {
    return (double) sum;
  }

  public String toString() {
    return String.valueOf(sum);
  }
}
