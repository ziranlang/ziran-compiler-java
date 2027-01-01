package java.util.concurrent.locks;

import java.lang.Turn;
import java.util.concurrent.TimeUnit;

/** A lock that one thread holds, any number of times. Other threads go on while one waits. */
public class ReentrantLock implements Lock, ReentrantLock.Holder {
  /** A lock that its conditions give up while they wait. */
  interface Holder {
    void checkOwner();

    /** Gives the lock up. Answers how often the thread had it. */
    int release();

    void retake(int held);
  }

  private final boolean fair;
  private Thread owner;
  private int holds;
  private int queued;
  private Entry entries;

  public ReentrantLock() {
    this(false);
  }

  public ReentrantLock(boolean fair) {
    this.fair = fair;
  }

  /** Waits for the lock. STOPS says whether an interruption ends this, UNTIL 0 is no limit. */
  private boolean take(boolean stops, double until) throws InterruptedException {
    Thread self = Thread.currentThread();
    if (stops) {
      Turn.checkInterrupted(null);
    }
    if (owner != null && owner != self) {
      queued++;
      Entry entry = new Entry(self, entries);
      entries = entry;
      Turn.await(() -> owner == null || (stops && self.isInterrupted()), until);
      queued--;
      entry.thread = null;
      while (entries != null && entries.thread == null) {
        entries = entries.next;
      }
      if (stops) {
        Turn.checkInterrupted(null);
      }
    }
    return tryLock();
  }

  @Override
  public void lock() {
    try {
      while (!take(false, 0)) {}
    } catch (InterruptedException e) {
      throw new IllegalStateException(e);
    }
  }

  @Override
  public void lockInterruptibly() throws InterruptedException {
    while (!take(true, 0)) {}
  }

  @Override
  public boolean tryLock() {
    Thread self = Thread.currentThread();
    if (owner != null && owner != self) {
      return false;
    }
    owner = self;
    holds++;
    return true;
  }

  @Override
  public boolean tryLock(long time, TimeUnit unit) throws InterruptedException {
    return take(true, Turn.after(unit.toNanos(time) / 1000000.0));
  }

  @Override
  public void checkOwner() {
    if (!isHeldByCurrentThread()) {
      throw new IllegalMonitorStateException();
    }
  }

  @Override
  public void unlock() {
    checkOwner();
    if (--holds == 0) {
      owner = null;
    }
  }

  @Override
  public int release() {
    int held = holds;
    holds = 0;
    owner = null;
    return held;
  }

  @Override
  public void retake(int held) {
    lock();
    holds = held;
  }

  @Override
  public Condition newCondition() {
    return new Signal(this);
  }

  public boolean isLocked() {
    return owner != null;
  }

  public boolean isHeldByCurrentThread() {
    return owner == Thread.currentThread();
  }

  public int getHoldCount() {
    return isHeldByCurrentThread() ? holds : 0;
  }

  public final boolean isFair() {
    return fair;
  }

  public final boolean hasQueuedThreads() {
    return queued > 0;
  }

  public final int getQueueLength() {
    return queued;
  }

  public final boolean hasQueuedThread(Thread thread) {
    if (thread == null) {
      throw new NullPointerException();
    }
    for (Entry e = entries; e != null; e = e.next) {
      if (e.thread == thread) {
        return true;
      }
    }
    return false;
  }

  public int getWaitQueueLength(Condition condition) {
    if (condition == null) {
      throw new NullPointerException();
    }
    if (!(condition instanceof Signal signal) || signal.holder != this) {
      throw new IllegalArgumentException("not owner");
    }
    checkOwner();
    return signal.count();
  }

  public boolean hasWaiters(Condition condition) {
    return getWaitQueueLength(condition) > 0;
  }

  @Override
  public String toString() {
    return "java.util.concurrent.locks.ReentrantLock"
        + (owner == null ? "[Unlocked]" : "[Locked by thread " + owner.getName() + "]");
  }

  /** Threads that wait for a signal, the one that waits longest first. */
  static final class Signal implements Condition {
    final Holder holder;
    private Waiter first, last;

    Signal(Holder holder) {
      this.holder = holder;
    }

    /** How many threads wait. */
    int count() {
      int count = 0;
      for (Waiter w = first; w != null; w = w.next) {
        count += w.signalled ? 0 : 1;
      }
      return count;
    }

    private boolean await(boolean stops, double until) throws InterruptedException {
      holder.checkOwner();
      if (stops) {
        Turn.checkInterrupted(null);
      }
      Thread self = Thread.currentThread();
      Waiter waiter = new Waiter();
      if (first == null) {
        first = waiter;
      } else {
        last.next = waiter;
      }
      last = waiter;
      int held = holder.release();
      Turn.await(() -> waiter.signalled || (stops && self.isInterrupted()), until);
      boolean signalled = waiter.signalled;
      waiter.signalled = true;
      holder.retake(held);
      if (stops && !signalled) {
        Turn.checkInterrupted(null);
      }
      return signalled;
    }

    @Override
    public void await() throws InterruptedException {
      await(true, 0);
    }

    @Override
    public boolean await(long time, TimeUnit unit) throws InterruptedException {
      return awaitNanos(unit.toNanos(time)) > 0;
    }

    @Override
    public long awaitNanos(long nanoseconds) throws InterruptedException {
      long end = System.nanoTime() + nanoseconds;
      await(true, Turn.after(nanoseconds / 1000000.0));
      return end - System.nanoTime();
    }

    @Override
    public void awaitUninterruptibly() {
      try {
        await(false, 0);
      } catch (InterruptedException e) {
        throw new IllegalStateException(e);
      }
    }

    private boolean wake() {
      while (first != null) {
        Waiter waiter = first;
        first = waiter.next;
        if (!waiter.signalled) {
          waiter.signalled = true;
          return true;
        }
      }
      return false;
    }

    @Override
    public void signal() {
      holder.checkOwner();
      wake();
    }

    @Override
    public void signalAll() {
      holder.checkOwner();
      while (wake()) {}
    }
  }

  /** A thread that waits for the lock. */
  private static final class Entry {
    Thread thread;
    final Entry next;

    Entry(Thread thread, Entry next) {
      this.thread = thread;
      this.next = next;
    }
  }

  private static final class Waiter {
    boolean signalled;
    Waiter next;
  }
}
