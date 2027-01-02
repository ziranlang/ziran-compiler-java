package java.util.concurrent.locks;

import java.lang.Turn;

/** Each thread can wait for a permit that another thread gives it. */
public class LockSupport {
  private LockSupport() {}

  public static void park() {
    Turn.park(null, 0);
  }

  public static void park(Object blocker) {
    Turn.park(blocker, 0);
  }

  public static void parkNanos(long nanoseconds) {
    parkNanos(null, nanoseconds);
  }

  public static void parkNanos(Object blocker, long nanoseconds) {
    if (nanoseconds > 0) Turn.park(blocker, Turn.after(nanoseconds / 1000000.0));
  }

  public static void parkUntil(long deadline) {
    parkUntil(null, deadline);
  }

  public static void parkUntil(Object blocker, long deadline) {
    Turn.park(blocker, Turn.after(Math.max(0, deadline - System.currentTimeMillis())));
  }

  public static void unpark(Thread thread) {
    if (thread != null) Turn.unpark(thread);
  }

  public static Object getBlocker(Thread thread) {
    return Turn.blocker(thread);
  }

  public static void setCurrentBlocker(Object blocker) {
    Turn.blocks(blocker);
  }
}
