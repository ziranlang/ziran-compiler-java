package java.util.concurrent;

import java.lang.Turn;

/** Threads wait here until something has happened a number of times. */
public class CountDownLatch {
  private long count;

  public CountDownLatch(int count) {
    if (count < 0) throw new IllegalArgumentException("count < 0");
    this.count = count;
  }

  public void countDown() {
    if (count > 0) count--;
  }

  public long getCount() {
    return count;
  }

  public void await() throws InterruptedException {
    Turn.checkInterrupted(null);
    Turn.waits(() -> count == 0, 0);
  }

  public boolean await(long time, TimeUnit unit) throws InterruptedException {
    Turn.checkInterrupted(null);
    return Turn.waits(() -> count == 0, unit.$end(time));
  }

  @Override
  public String toString() {
    return "java.util.concurrent.CountDownLatch@" + Integer.toHexString(hashCode()) + "[Count = " + count + "]";
  }
}
