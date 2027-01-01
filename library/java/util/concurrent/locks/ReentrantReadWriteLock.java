package java.util.concurrent.locks;

import java.lang.Turn;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** A lock that either one writer has, or any number of readers. */
public class ReentrantReadWriteLock implements ReadWriteLock {
  private final boolean fair;
  private final ReadLock reading = new ReadLock(this);
  private final WriteLock writing = new WriteLock(this);
  /** One entry for each time that a thread has the read lock. */
  private final List<Thread> readers = new ArrayList<>();
  private final List<Thread> queue = new ArrayList<>();
  private Thread writer;
  private int holds;

  public ReentrantReadWriteLock() {
    this(false);
  }

  public ReentrantReadWriteLock(boolean fair) {
    this.fair = fair;
  }

  @Override
  public ReadLock readLock() {
    return reading;
  }

  @Override
  public WriteLock writeLock() {
    return writing;
  }

  private boolean open(Thread self, boolean read) {
    return writer == self || (writer == null && (read || readers.isEmpty()));
  }

  private boolean take(Thread self, boolean read) {
    if (!open(self, read)) return false;
    if (read) {
      readers.add(self);
    } else {
      writer = self;
      holds++;
    }
    return true;
  }

  /** Waits for the lock. STOPS says whether an interruption ends this, UNTIL 0 is no limit. */
  private boolean take(boolean read, boolean stops, double until) throws InterruptedException {
    Thread self = Thread.currentThread();
    if (stops) Turn.checkInterrupted(null);
    if (!open(self, read)) {
      queue.add(self);
      try {
        if (stops) {
          Turn.waits(() -> open(self, read), until);
        } else {
          Turn.await(() -> open(self, read), until);
        }
      } finally {
        queue.remove(self);
      }
    }
    return take(self, read);
  }

  private void lock(boolean read) {
    try {
      take(read, false, 0);
    } catch (InterruptedException e) {
      throw new IllegalStateException(e);
    }
  }

  public final boolean isFair() {
    return fair;
  }

  public int getReadLockCount() {
    return readers.size();
  }

  public int getReadHoldCount() {
    Thread self = Thread.currentThread();
    int count = 0;
    for (Thread reader : readers) count += reader == self ? 1 : 0;
    return count;
  }

  public boolean isWriteLocked() {
    return writer != null;
  }

  public boolean isWriteLockedByCurrentThread() {
    return writer == Thread.currentThread();
  }

  public int getWriteHoldCount() {
    return isWriteLockedByCurrentThread() ? holds : 0;
  }

  public final boolean hasQueuedThreads() {
    return !queue.isEmpty();
  }

  public final boolean hasQueuedThread(Thread thread) {
    if (thread == null) throw new NullPointerException();
    return queue.contains(thread);
  }

  public final int getQueueLength() {
    return queue.size();
  }

  private ReentrantLock.Signal signal(Condition condition) {
    if (condition == null) throw new NullPointerException();
    if (!(condition instanceof ReentrantLock.Signal) || ((ReentrantLock.Signal) condition).holder != writing) {
      throw new IllegalArgumentException("not owner");
    }
    writing.checkOwner();
    return (ReentrantLock.Signal) condition;
  }

  public int getWaitQueueLength(Condition condition) {
    return signal(condition).count();
  }

  public boolean hasWaiters(Condition condition) {
    return getWaitQueueLength(condition) > 0;
  }

  @Override
  public String toString() {
    return "java.util.concurrent.locks.ReentrantReadWriteLock@" + Integer.toHexString(hashCode())
        + "[Write locks = " + holds + ", Read locks = " + readers.size() + "]";
  }

  public static class ReadLock implements Lock {
    private final ReentrantReadWriteLock both;

    protected ReadLock(ReentrantReadWriteLock both) {
      this.both = both;
    }

    @Override
    public void lock() {
      both.lock(true);
    }

    @Override
    public void lockInterruptibly() throws InterruptedException {
      both.take(true, true, 0);
    }

    @Override
    public boolean tryLock() {
      return both.take(Thread.currentThread(), true);
    }

    @Override
    public boolean tryLock(long time, TimeUnit unit) throws InterruptedException {
      return both.take(true, true, Turn.after(unit.toNanos(time) / 1000000.0));
    }

    @Override
    public void unlock() {
      if (!both.readers.remove(Thread.currentThread())) {
        throw new IllegalMonitorStateException("attempt to unlock read lock, not locked by current thread");
      }
    }

    @Override
    public Condition newCondition() {
      throw new UnsupportedOperationException();
    }
  }

  public static class WriteLock implements Lock, ReentrantLock.Holder {
    private final ReentrantReadWriteLock both;

    protected WriteLock(ReentrantReadWriteLock both) {
      this.both = both;
    }

    @Override
    public void lock() {
      both.lock(false);
    }

    @Override
    public void lockInterruptibly() throws InterruptedException {
      both.take(false, true, 0);
    }

    @Override
    public boolean tryLock() {
      return both.take(Thread.currentThread(), false);
    }

    @Override
    public boolean tryLock(long time, TimeUnit unit) throws InterruptedException {
      return both.take(false, true, Turn.after(unit.toNanos(time) / 1000000.0));
    }

    @Override
    public void checkOwner() {
      if (!isHeldByCurrentThread()) throw new IllegalMonitorStateException();
    }

    @Override
    public void unlock() {
      checkOwner();
      if (--both.holds == 0) both.writer = null;
    }

    @Override
    public int release() {
      int held = both.holds;
      both.holds = 0;
      both.writer = null;
      return held;
    }

    @Override
    public void retake(int held) {
      lock();
      both.holds = held;
    }

    @Override
    public Condition newCondition() {
      return new ReentrantLock.Signal(this);
    }

    public boolean isHeldByCurrentThread() {
      return both.isWriteLockedByCurrentThread();
    }

    public int getHoldCount() {
      return both.getWriteHoldCount();
    }
  }
}
