package java.util.concurrent.atomic;

/** A sum that many threads add to. Threads take turns, so one value is enough. */
public class DoubleAdder {
  private double sum;

  public void add(double more) {
    sum = sum + more;
  }

  public double sum() {
    return sum;
  }

  public void reset() {
    sum = 0;
  }

  public double sumThenReset() {
    double old = sum;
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
