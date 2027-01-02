package java.util.concurrent.locks;

import java.lang.Turn;
import java.util.ArrayList;
import java.util.Collection;
import java.util.concurrent.TimeUnit;

/** What a lock needs besides its rules: a number for its state and a queue of threads. */
public abstract class AbstractQueuedLongSynchronizer extends AbstractOwnableSynchronizer {
  private static final class Waiting {
    final Thread thread = Thread.currentThread();
    final boolean shared;
    boolean tries = true;

    Waiting(boolean shared) {
      this.shared = shared;
    }
  }

  private long $state;
  private boolean $contended;
  private final ArrayList<Waiting> $queue = new ArrayList<Waiting>();

  protected AbstractQueuedLongSynchronizer() {}

  protected final long getState() {
    return $state;
  }

  protected final void setState(long state) {
    $state = state;
  }

  protected final boolean compareAndSetState(long expected, long state) {
    if ($state != expected) return false;
    $state = state;
    return true;
  }

  protected boolean tryAcquire(long count) {
    throw new UnsupportedOperationException();
  }

  protected boolean tryRelease(long count) {
    throw new UnsupportedOperationException();
  }

  protected long tryAcquireShared(long count) {
    throw new UnsupportedOperationException();
  }

  protected boolean tryReleaseShared(long count) {
    throw new UnsupportedOperationException();
  }

  protected boolean isHeldExclusively() {
    throw new UnsupportedOperationException();
  }

  private void $wakeFirst() {
    if (!$queue.isEmpty()) $queue.get(0).tries = true;
  }

  /** Waits in the queue until the rules allow it. STOPS says whether an interruption ends it. */
  private boolean $take(long count, boolean shared, boolean stops, double until)
      throws InterruptedException {
    if (stops) Turn.checkInterrupted(null);
    if (shared ? tryAcquireShared(count) >= 0 : tryAcquire(count)) return true;
    Waiting self = new Waiting(shared);
    $queue.add(self);
    $contended = true;
    boolean next = false;
    try {
      for (;;) {
        if ($queue.get(0) == self) {
          long left = shared ? tryAcquireShared(count) : tryAcquire(count) ? 0 : -1;
          if (left >= 0) {
            next = left > 0;
            return true;
          }
        }
        self.tries = false;
        if (until != 0 && Turn.after(0) >= until) {
          next = true;
          return false;
        }
        Turn.await(() -> self.tries || (stops && self.thread.isInterrupted()), until);
        if (stops && self.thread.isInterrupted()) {
          next = true;
          Turn.checkInterrupted(null);
        }
      }
    } finally {
      $queue.remove(self);
      if (next || (shared && !$queue.isEmpty() && $queue.get(0).shared)) $wakeFirst();
    }
  }

  public final void acquire(long count) {
    try {
      $take(count, false, false, 0);
    } catch (InterruptedException e) {
      throw new IllegalStateException(e);
    }
  }

  public final void acquireInterruptibly(long count) throws InterruptedException {
    $take(count, false, true, 0);
  }

  public final boolean tryAcquireNanos(long count, long nanoseconds) throws InterruptedException {
    return $take(count, false, true, Turn.after(nanoseconds / 1000000.0));
  }

  public final boolean release(long count) {
    if (!tryRelease(count)) return false;
    $wakeFirst();
    return true;
  }

  public final void acquireShared(long count) {
    try {
      $take(count, true, false, 0);
    } catch (InterruptedException e) {
      throw new IllegalStateException(e);
    }
  }

  public final void acquireSharedInterruptibly(long count) throws InterruptedException {
    $take(count, true, true, 0);
  }

  public final boolean tryAcquireSharedNanos(long count, long nanoseconds) throws InterruptedException {
    return $take(count, true, true, Turn.after(nanoseconds / 1000000.0));
  }

  public final boolean releaseShared(long count) {
    if (!tryReleaseShared(count)) return false;
    $wakeFirst();
    return true;
  }

  public final boolean hasQueuedThreads() {
    return !$queue.isEmpty();
  }

  public final boolean hasContended() {
    return $contended;
  }

  public final Thread getFirstQueuedThread() {
    return $queue.isEmpty() ? null : $queue.get(0).thread;
  }

  public final boolean isQueued(Thread thread) {
    if (thread == null) throw new NullPointerException();
    return getQueuedThreads().contains(thread);
  }

  public final boolean hasQueuedPredecessors() {
    return !$queue.isEmpty() && $queue.get(0).thread != Thread.currentThread();
  }

  public final int getQueueLength() {
    return $queue.size();
  }

  public final Collection<Thread> getQueuedThreads() {
    ArrayList<Thread> threads = new ArrayList<Thread>();
    for (int i = $queue.size(); i-- > 0; ) threads.add($queue.get(i).thread);
    return threads;
  }

  private Collection<Thread> $threads(boolean shared) {
    ArrayList<Thread> threads = new ArrayList<Thread>();
    for (int i = $queue.size(); i-- > 0; ) {
      if ($queue.get(i).shared == shared) threads.add($queue.get(i).thread);
    }
    return threads;
  }

  public final Collection<Thread> getExclusiveQueuedThreads() {
    return $threads(false);
  }

  public final Collection<Thread> getSharedQueuedThreads() {
    return $threads(true);
  }

  public String toString() {
    return super.toString() + "[State = " + $state + ", " + (hasQueuedThreads() ? "non" : "") + "empty queue]";
  }

  public final boolean owns(ConditionObject condition) {
    return condition.$lock() == this;
  }

  private void $check(ConditionObject condition) {
    if (!owns(condition)) throw new IllegalArgumentException("Not owner");
  }

  public final boolean hasWaiters(ConditionObject condition) {
    $check(condition);
    return condition.hasWaiters();
  }

  public final int getWaitQueueLength(ConditionObject condition) {
    $check(condition);
    return condition.getWaitQueueLength();
  }

  public final Collection<Thread> getWaitingThreads(ConditionObject condition) {
    $check(condition);
    return condition.getWaitingThreads();
  }

  /** Threads that gave up the lock until a signal. */
  public class ConditionObject implements Condition {
    private final ArrayList<Waiting> $waiting = new ArrayList<Waiting>();

    public ConditionObject() {}

    AbstractQueuedLongSynchronizer $lock() {
      return AbstractQueuedLongSynchronizer.this;
    }

    private boolean $wait(boolean stops, double until) throws InterruptedException {
      if (stops) Turn.checkInterrupted(null);
      Waiting self = new Waiting(false);
      self.tries = false;
      long held = getState();
      $waiting.add(self);
      if (!release(held)) {
        $waiting.remove(self);
        throw new IllegalMonitorStateException();
      }
      Turn.await(() -> self.tries || (stops && self.thread.isInterrupted()), until);
      boolean signalled = self.tries;
      $waiting.remove(self);
      acquire(held);
      if (stops && !signalled) Turn.checkInterrupted(null);
      return signalled;
    }

    public final void await() throws InterruptedException {
      $wait(true, 0);
    }

    public final void awaitUninterruptibly() {
      try {
        $wait(false, 0);
      } catch (InterruptedException e) {
        throw new IllegalStateException(e);
      }
    }

    public final long awaitNanos(long nanoseconds) throws InterruptedException {
      long end = System.nanoTime() + nanoseconds;
      $wait(true, Turn.after(nanoseconds / 1000000.0));
      return end - System.nanoTime();
    }

    public final boolean await(long time, TimeUnit unit) throws InterruptedException {
      return $wait(true, Turn.after(unit.toNanos(time) / 1000000.0));
    }

    public final void signal() {
      if (!isHeldExclusively()) throw new IllegalMonitorStateException();
      if (!$waiting.isEmpty()) $waiting.remove(0).tries = true;
    }

    public final void signalAll() {
      if (!isHeldExclusively()) throw new IllegalMonitorStateException();
      for (Waiting each : $waiting) each.tries = true;
      $waiting.clear();
    }

    protected final boolean hasWaiters() {
      return getWaitQueueLength() > 0;
    }

    protected final int getWaitQueueLength() {
      if (!isHeldExclusively()) throw new IllegalMonitorStateException();
      return $waiting.size();
    }

    protected final Collection<Thread> getWaitingThreads() {
      if (!isHeldExclusively()) throw new IllegalMonitorStateException();
      ArrayList<Thread> threads = new ArrayList<Thread>();
      for (Waiting each : $waiting) threads.add(each.thread);
      return threads;
    }
  }
}
