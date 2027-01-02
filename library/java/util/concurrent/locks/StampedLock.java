package java.util.concurrent.locks;

import java.lang.Turn;
import java.util.concurrent.TimeUnit;

/** A lock for one writer or several readers, and for readers that look afterwards whether a
 * writer came between. Each lock gives a number, which the unlock takes. */
public class StampedLock {
  private static final long WRITER = 128, READERS = 127, LOCKS = 255;

  private long state = 256;

  public StampedLock() {}

  private static long version(long stamp) {
    return stamp - (stamp & READERS);
  }

  public long tryWriteLock() {
    return (state & LOCKS) == 0 ? state += WRITER : 0;
  }

  public long tryReadLock() {
    return (state & LOCKS) < 126 ? ++state : 0;
  }

  /** Waits for a lock. STOPS says whether an interruption ends this, UNTIL 0 is no limit. */
  private long take(boolean writes, boolean stops, double until) throws InterruptedException {
    if (stops) Turn.checkInterrupted(null);
    Thread self = Thread.currentThread();
    for (;;) {
      long stamp = writes ? tryWriteLock() : tryReadLock();
      if (stamp != 0 || (until != 0 && Turn.after(0) >= until)) return stamp;
      Turn.await(() -> (state & (writes ? LOCKS : WRITER)) == 0 || (stops && self.isInterrupted()), until);
      if (stops) Turn.checkInterrupted(null);
    }
  }

  private long waits(boolean writes) {
    try {
      return take(writes, false, 0);
    } catch (InterruptedException e) {
      throw new IllegalStateException(e);
    }
  }

  public long writeLock() {
    return waits(true);
  }

  public long writeLockInterruptibly() throws InterruptedException {
    return take(true, true, 0);
  }

  public long tryWriteLock(long time, TimeUnit unit) throws InterruptedException {
    return take(true, true, Turn.after(unit.toNanos(time) / 1000000.0));
  }

  public long readLock() {
    return waits(false);
  }

  public long readLockInterruptibly() throws InterruptedException {
    return take(false, true, 0);
  }

  public long tryReadLock(long time, TimeUnit unit) throws InterruptedException {
    return take(false, true, Turn.after(unit.toNanos(time) / 1000000.0));
  }

  public long tryOptimisticRead() {
    return (state & WRITER) == 0 ? version(state) : 0;
  }

  public boolean validate(long stamp) {
    return version(stamp) == version(state);
  }

  public void unlockWrite(long stamp) {
    if (state != stamp || (stamp & WRITER) == 0) throw new IllegalMonitorStateException();
    state += WRITER;
  }

  public void unlockRead(long stamp) {
    if ((stamp & READERS) == 0 || version(stamp) != version(state) || (state & READERS) == 0) {
      throw new IllegalMonitorStateException();
    }
    state--;
  }

  public void unlock(long stamp) {
    if ((stamp & WRITER) != 0) unlockWrite(stamp);
    else unlockRead(stamp);
  }

  public long tryConvertToWriteLock(long stamp) {
    if (version(stamp) != version(state)) return 0;
    long held = state & LOCKS;
    long had = stamp & LOCKS;
    if (held == 0) return had != 0 ? 0 : (state += WRITER);
    if (held == WRITER) return had != held ? 0 : stamp;
    return held == 1 && had != 0 ? (state += WRITER - 1) : 0;
  }

  public long tryConvertToReadLock(long stamp) {
    if (version(stamp) != version(state)) return 0;
    long had = stamp & LOCKS;
    if (had >= WRITER) return state != stamp ? 0 : (state += WRITER + 1);
    if (had == 0) return tryReadLock();
    return (state & LOCKS) == 0 ? 0 : stamp;
  }

  public long tryConvertToOptimisticRead(long stamp) {
    if (version(stamp) != version(state)) return 0;
    long had = stamp & LOCKS;
    if (had >= WRITER) return state != stamp ? 0 : (state += WRITER);
    if (had == 0) return stamp;
    return (state & LOCKS) == 0 ? 0 : version(--state);
  }

  public boolean tryUnlockWrite() {
    if ((state & WRITER) == 0) return false;
    state += WRITER;
    return true;
  }

  public boolean tryUnlockRead() {
    if ((state & LOCKS) == 0 || (state & WRITER) != 0) return false;
    state--;
    return true;
  }

  public boolean isWriteLocked() {
    return (state & WRITER) != 0;
  }

  public boolean isReadLocked() {
    return (state & READERS) != 0;
  }

  public static boolean isWriteLockStamp(long stamp) {
    return (stamp & LOCKS) == WRITER;
  }

  public static boolean isReadLockStamp(long stamp) {
    return (stamp & READERS) != 0;
  }

  public static boolean isLockStamp(long stamp) {
    return (stamp & LOCKS) != 0;
  }

  public static boolean isOptimisticReadStamp(long stamp) {
    return (stamp & LOCKS) == 0 && stamp != 0;
  }

  public int getReadLockCount() {
    return (int) (state & READERS);
  }

  public String toString() {
    return super.toString() + (isWriteLocked() ? "[Write-locked]"
        : isReadLocked() ? "[Read-locks:" + getReadLockCount() + "]" : "[Unlocked]");
  }

  /** One side of this lock as a lock without numbers. */
  private final class Side implements Lock {
    private final boolean writes;

    Side(boolean writes) {
      this.writes = writes;
    }

    public void lock() {
      waits(writes);
    }

    public void lockInterruptibly() throws InterruptedException {
      take(writes, true, 0);
    }

    public boolean tryLock() {
      return (writes ? tryWriteLock() : tryReadLock()) != 0;
    }

    public boolean tryLock(long time, TimeUnit unit) throws InterruptedException {
      return take(writes, true, Turn.after(unit.toNanos(time) / 1000000.0)) != 0;
    }

    public void unlock() {
      if (!(writes ? tryUnlockWrite() : tryUnlockRead())) throw new IllegalMonitorStateException();
    }

    public Condition newCondition() {
      throw new UnsupportedOperationException();
    }
  }

  public Lock asReadLock() {
    return new Side(false);
  }

  public Lock asWriteLock() {
    return new Side(true);
  }

  public ReadWriteLock asReadWriteLock() {
    return new ReadWriteLock() {
      public Lock readLock() {
        return asReadLock();
      }

      public Lock writeLock() {
        return asWriteLock();
      }
    };
  }
}
