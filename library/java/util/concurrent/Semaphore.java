package java.util.concurrent;

import java.lang.Turn;

/** A number of permits that threads take and give back. */
public class Semaphore {
  private final boolean fair;
  private int permits, waiting;

  public Semaphore(int permits) {
    this(permits, false);
  }

  public Semaphore(int permits, boolean fair) {
    this.permits = permits;
    this.fair = fair;
  }

  private static void check(int count) {
    if (count < 0) throw new IllegalArgumentException();
  }

  public void acquire() throws InterruptedException {
    acquire(1);
  }

  public void acquire(int count) throws InterruptedException {
    tryAcquire(count, 0);
  }

  public void acquireUninterruptibly() {
    acquireUninterruptibly(1);
  }

  public void acquireUninterruptibly(int count) {
    check(count);
    waiting++;
    Turn.await(() -> permits >= count, 0);
    waiting--;
    permits -= count;
  }

  public boolean tryAcquire() {
    return tryAcquire(1);
  }

  public boolean tryAcquire(int count) {
    check(count);
    if (permits < count) return false;
    permits -= count;
    return true;
  }

  public boolean tryAcquire(long time, TimeUnit unit) throws InterruptedException {
    return tryAcquire(1, unit.$end(time));
  }

  public boolean tryAcquire(int count, long time, TimeUnit unit) throws InterruptedException {
    return tryAcquire(count, unit.$end(time));
  }

  private boolean tryAcquire(int count, double until) throws InterruptedException {
    check(count);
    Turn.checkInterrupted(null);
    waiting++;
    try {
      return Turn.waits(() -> permits >= count, until) && tryAcquire(count);
    } finally {
      waiting--;
    }
  }

  public void release() {
    release(1);
  }

  public void release(int count) {
    check(count);
    if (permits > Integer.MAX_VALUE - count) throw new Error("Maximum permit count exceeded");
    permits += count;
  }

  public int availablePermits() {
    return permits;
  }

  public int drainPermits() {
    int before = permits;
    permits = 0;
    return before;
  }

  protected void reducePermits(int count) {
    check(count);
    permits -= count;
  }

  public boolean isFair() {
    return fair;
  }

  public final boolean hasQueuedThreads() {
    return waiting > 0;
  }

  public final int getQueueLength() {
    return waiting;
  }

  @Override
  public String toString() {
    return "java.util.concurrent.Semaphore@" + Integer.toHexString(hashCode()) + "[Permits = " + permits + "]";
  }
}
