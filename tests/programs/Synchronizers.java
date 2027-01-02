import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.concurrent.locks.*;
public class Synchronizers {
  static class Mutex {
    private static class Sync extends AbstractQueuedSynchronizer {
      protected boolean isHeldExclusively() {
        return getState() == 1;
      }
      public boolean tryAcquire(int a) {
        if (compareAndSetState(0, 1)) {
          setExclusiveOwnerThread(Thread.currentThread());
          return true;
        }
        return false;
      }
      protected boolean tryRelease(int r) {
        if (getState() == 0)
          throw new IllegalMonitorStateException();
        setExclusiveOwnerThread(null);
        setState(0);
        return true;
      }
      Condition newCondition() {
        return new ConditionObject();
      }
    }
    final Sync sync = new Sync();
    void lock() {
      sync.acquire(1);
    }
    boolean tryLock() {
      return sync.tryAcquire(1);
    }
    void unlock() {
      sync.release(1);
    }
  }
  static class Latch extends AbstractQueuedSynchronizer {
    protected int tryAcquireShared(int i) {
      return getState() != 0 ? 1 : -1;
    }
    protected boolean tryReleaseShared(int i) {
      setState(1);
      return true;
    }
  }
  static class Box {
    volatile int count;
    volatile long total;
    volatile String name = "n";
  }
  static final AtomicIntegerFieldUpdater<Box> COUNT =
      AtomicIntegerFieldUpdater.newUpdater(Box.class, "count");
  static final AtomicLongFieldUpdater<Box> TOTAL =
      AtomicLongFieldUpdater.newUpdater(Box.class, "total");
  static final AtomicReferenceFieldUpdater<Box, String> NAME =
      AtomicReferenceFieldUpdater.newUpdater(Box.class, String.class, "name");
  public static void main(String[] x0) throws Exception {
    Mutex m = new Mutex();
    int[] n = {0};
    Thread[] ts = new Thread[4];
    for (int i = 0; i < 4; i++) {
      ts[i] = new Thread(() -> {
        for (int k = 0; k < 5; k++) {
          m.lock();
          try {
            int v = n[0];
            Thread.sleep(0, 1000);
            n[0] = v + 1;
          } catch (InterruptedException e) {
          } finally {
            m.unlock();
          }
        }
      });
      ts[i].start();
    }
    for (Thread t : ts)
      t.join();
    System.out.println(n[0] + " " + m.tryLock() + m.tryLock()
        + m.sync.hasQueuedThreads() + m.sync.toString().replaceAll("^.*\\[", "["));
    m.unlock();
    try {
      m.unlock();
    } catch (IllegalMonitorStateException e) {
      System.out.println("imse");
    }
    Condition c = m.sync.newCondition();
    boolean[] ready = {false};
    Thread w = new Thread(() -> {
      m.lock();
      try {
        while (!ready[0])
          c.await();
        System.out.println("woke");
      } catch (InterruptedException e) {
      } finally {
        m.unlock();
      }
    });
    w.start();
    Thread.sleep(5);
    m.lock();
    ready[0] = true;
    c.signalAll();
    m.unlock();
    w.join();
    m.lock();
    System.out.println(c.await(2, TimeUnit.MILLISECONDS));
    m.unlock();
    Latch l = new Latch();
    Thread a = new Thread(() -> {
      l.acquireShared(1);
      System.out.println("through");
    });
    a.start();
    Thread.sleep(3);
    System.out.println(l.getQueueLength() + " " + l.tryAcquireSharedNanos(1, 1000));
    l.releaseShared(1);
    a.join();
    Thread p = new Thread(() -> {
      LockSupport.park("why");
      System.out.println("unparked");
      LockSupport.parkNanos(1000);
    });
    p.start();
    Thread.sleep(3);
    System.out.println(LockSupport.getBlocker(p));
    LockSupport.unpark(p);
    p.join();
    LockSupport.unpark(Thread.currentThread());
    LockSupport.park();
    System.out.println("permit");
    StampedLock s = new StampedLock();
    long o = s.tryOptimisticRead();
    System.out.println(o + " " + s.validate(o));
    long wr = s.writeLock();
    System.out.println(wr + " " + s.validate(o) + s.isWriteLocked() + s.tryReadLock()
        + " " + s.tryOptimisticRead());
    s.unlockWrite(wr);
    long r1 = s.readLock(), r2 = s.readLock();
    System.out.println(
        r1 + " " + r2 + " " + s.getReadLockCount() + " " + s.tryConvertToWriteLock(r1));
    s.unlockRead(r2);
    long up = s.tryConvertToWriteLock(r1);
    System.out.println(up + " " + StampedLock.isWriteLockStamp(up)
        + s.toString().replaceAll("^.*\\[", "["));
    long down = s.tryConvertToReadLock(up);
    System.out.println(down + " " + s.isReadLocked());
    s.unlock(down);
    try {
      s.unlock(down);
    } catch (IllegalMonitorStateException e) {
      System.out.println("imse2");
    }
    Lock rl = s.asReadLock();
    rl.lock();
    System.out.println(s.asWriteLock().tryLock() + " " + s.tryUnlockRead());
    Box b = new Box();
    COUNT.incrementAndGet(b);
    COUNT.addAndGet(b, 4);
    TOTAL.getAndAdd(b, 10L);
    System.out.println(b.count + " " + b.total + " " + NAME.getAndSet(b, "z") + b.name
        + COUNT.compareAndSet(b, 5, 6) + COUNT.updateAndGet(b, q -> q * 2)
        + NAME.accumulateAndGet(b, "y", String::concat) + TOTAL.get(b));
    ExecutorService ex =
        Executors.unconfigurableExecutorService(Executors.newFixedThreadPool(2));
    List<Callable<String>> two = List.of(() -> {
      Thread.sleep(40);
      return "slow";
    }, () -> "fast");
    System.out.println(ex.invokeAny(two, 1, TimeUnit.SECONDS));
    try {
      ex.invokeAny(List.of((Callable<Integer>) () -> {
        Thread.sleep(300);
        return 1;
      }),
          3, TimeUnit.MILLISECONDS);
    } catch (TimeoutException e) {
      System.out.println("late");
    }
    ex.shutdownNow();
    ScheduledExecutorService se = Executors.unconfigurableScheduledExecutorService(
        Executors.newScheduledThreadPool(1));
    System.out.println(se.schedule(() -> 5, 1, TimeUnit.MILLISECONDS).get());
    se.shutdown();
  }
}
