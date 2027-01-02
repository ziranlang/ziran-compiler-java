package java.util.concurrent;

import java.lang.Turn;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.RejectedExecutionException;

/** Threads that take work from one queue. */
public class ThreadPoolExecutor extends AbstractExecutorService {
  private static final int RUNNING = 0, SHUTDOWN = 1, STOPPED = 2;

  private final BlockingQueue<Runnable> queue;
  private final List<Worker> workers = new ArrayList<>();
  private ThreadFactory factory;
  private RejectedExecutionHandler handler;
  private int core, most, largest, state;
  private long idle, completed;
  private boolean coreEnds, terminated;

  public ThreadPoolExecutor(int core, int most, long idle, TimeUnit unit, BlockingQueue<Runnable> queue) {
    this(core, most, idle, unit, queue, Executors.defaultThreadFactory(), new AbortPolicy());
  }

  public ThreadPoolExecutor(int core, int most, long idle, TimeUnit unit, BlockingQueue<Runnable> queue,
      ThreadFactory factory) {
    this(core, most, idle, unit, queue, factory, new AbortPolicy());
  }

  public ThreadPoolExecutor(int core, int most, long idle, TimeUnit unit, BlockingQueue<Runnable> queue,
      RejectedExecutionHandler handler) {
    this(core, most, idle, unit, queue, Executors.defaultThreadFactory(), handler);
  }

  public ThreadPoolExecutor(int core, int most, long idle, TimeUnit unit, BlockingQueue<Runnable> queue,
      ThreadFactory factory, RejectedExecutionHandler handler) {
    if (core < 0 || most <= 0 || most < core || idle < 0) throw new IllegalArgumentException();
    if (queue == null || factory == null || handler == null) throw new NullPointerException();
    this.core = core;
    this.most = most;
    this.idle = unit.toNanos(idle);
    this.queue = queue;
    this.factory = factory;
    this.handler = handler;
  }

  /** A thread and the work it has now. */
  private final class Worker implements Runnable {
    Runnable first;
    Thread thread;
    boolean busy;
    long completed;

    Worker(Runnable first) {
      this.first = first;
      thread = factory.newThread(this);
    }

    @Override
    public void run() {
      boolean failed = true;
      try {
        Runnable work = first;
        first = null;
        while (work != null || (work = next()) != null) {
          busy = true;
          if (state < STOPPED) Turn.wasInterrupted();
          try {
            beforeExecute(thread, work);
            try {
              work.run();
              afterExecute(work, null);
            } catch (Throwable error) {
              afterExecute(work, error);
              throw error;
            }
          } finally {
            work = null;
            completed++;
            busy = false;
          }
        }
        failed = false;
      } finally {
        ended(this, failed);
      }
    }
  }

  /** The next work for a thread, or null when the thread has to end. */
  private Runnable next() {
    while (true) {
      if (state == STOPPED || (state == SHUTDOWN && queue.isEmpty())) return null;
      boolean timed = coreEnds || workers.size() > core;
      if (workers.size() > most && queue.isEmpty()) return null;
      try {
        Runnable work = timed ? queue.poll(idle, TimeUnit.NANOSECONDS) : queue.take();
        if (work != null) return work;
        if (workers.size() > 1 || queue.isEmpty()) return null;
      } catch (InterruptedException e) {
        // The state may have changed.
      }
    }
  }

  private void ended(Worker worker, boolean failed) {
    workers.remove(worker);
    completed += worker.completed;
    if (state < STOPPED) {
      int least = coreEnds ? 0 : core;
      if (least == 0 && !queue.isEmpty()) least = 1;
      if (failed ? state == RUNNING || !queue.isEmpty() : workers.size() < least && state == RUNNING) start(null);
    }
    finish();
  }

  private void finish() {
    if (!terminated && state != RUNNING && workers.isEmpty() && (state == STOPPED || queue.isEmpty())) {
      terminated = true;
      terminated();
    }
  }

  private void start(Runnable first) {
    Worker worker = new Worker(first);
    if (worker.thread == null) return;
    workers.add(worker);
    largest = Math.max(largest, workers.size());
    worker.thread.start();
  }

  @Override
  public void execute(Runnable work) {
    if (work == null) throw new NullPointerException();
    if (state != RUNNING) {
      reject(work);
    } else if (workers.size() < core) {
      start(work);
    } else if (queue.offer(work)) {
      if (workers.isEmpty()) start(null);
    } else if (workers.size() < most) {
      start(work);
    } else {
      reject(work);
    }
  }

  final void reject(Runnable work) {
    handler.rejectedExecution(work, this);
  }

  /** Puts WORK that has a time into the queue and sees to it that a thread waits for it. */
  final void plan(Runnable work) {
    if (state != RUNNING) {
      reject(work);
      return;
    }
    queue.add(work);
    ensure();
  }

  final void ensure() {
    if (workers.size() < core || workers.isEmpty()) start(null);
  }

  protected void beforeExecute(Thread thread, Runnable work) {}

  protected void afterExecute(Runnable work, Throwable error) {}

  protected void terminated() {}

  /** What a planned executor does with its queue at a shutdown. */
  void onShutdown() {}

  @Override
  public void shutdown() {
    if (state == RUNNING) {
      state = SHUTDOWN;
      onShutdown();
      for (Worker worker : workers) {
        if (!worker.busy) worker.thread.interrupt();
      }
    }
    finish();
  }

  @Override
  public List<Runnable> shutdownNow() {
    state = STOPPED;
    for (Worker worker : workers) worker.thread.interrupt();
    List<Runnable> left = new ArrayList<>();
    queue.drainTo(left);
    for (Runnable each : queue.toArray(new Runnable[0])) { // A DelayQueue gives only what is due.
      if (queue.remove(each)) left.add(each);
    }
    finish();
    return left;
  }

  @Override
  public boolean isShutdown() {
    return state != RUNNING;
  }

  public boolean isTerminating() {
    return state != RUNNING && !terminated;
  }

  @Override
  public boolean isTerminated() {
    return terminated;
  }

  @Override
  public boolean awaitTermination(long time, TimeUnit unit) throws InterruptedException {
    return terminated || Turn.waits(() -> terminated, unit.$end(time));
  }

  public int prestartAllCoreThreads() {
    int started = 0;
    for (; workers.size() < core; started++) start(null);
    return started;
  }

  public boolean prestartCoreThread() {
    if (workers.size() >= core) return false;
    start(null);
    return true;
  }

  public void allowCoreThreadTimeOut(boolean ends) {
    if (ends && idle <= 0) throw new IllegalArgumentException("Core threads must have nonzero keep alive times");
    coreEnds = ends;
  }

  public boolean allowsCoreThreadTimeOut() {
    return coreEnds;
  }

  public void setCorePoolSize(int size) {
    if (size < 0 || most < size) throw new IllegalArgumentException();
    core = size;
  }

  public int getCorePoolSize() {
    return core;
  }

  public void setMaximumPoolSize(int size) {
    if (size <= 0 || size < core) throw new IllegalArgumentException();
    most = size;
  }

  public int getMaximumPoolSize() {
    return most;
  }

  public void setKeepAliveTime(long time, TimeUnit unit) {
    if (time < 0) throw new IllegalArgumentException();
    idle = unit.toNanos(time);
  }

  public long getKeepAliveTime(TimeUnit unit) {
    return unit.convert(idle, TimeUnit.NANOSECONDS);
  }

  public void setThreadFactory(ThreadFactory factory) {
    if (factory == null) throw new NullPointerException();
    this.factory = factory;
  }

  public ThreadFactory getThreadFactory() {
    return factory;
  }

  public void setRejectedExecutionHandler(RejectedExecutionHandler handler) {
    if (handler == null) throw new NullPointerException();
    this.handler = handler;
  }

  public RejectedExecutionHandler getRejectedExecutionHandler() {
    return handler;
  }

  public BlockingQueue<Runnable> getQueue() {
    return queue;
  }

  public void purge() {
    queue.removeIf(work -> work instanceof Future<?> && ((Future<?>) work).isCancelled());
  }

  public boolean remove(Runnable work) {
    boolean removed = queue.remove(work);
    finish();
    return removed;
  }

  public int getPoolSize() {
    return workers.size();
  }

  public int getLargestPoolSize() {
    return largest;
  }

  public int getActiveCount() {
    int count = 0;
    for (Worker worker : workers) count += worker.busy ? 1 : 0;
    return count;
  }

  public long getCompletedTaskCount() {
    long count = completed;
    for (Worker worker : workers) count += worker.completed;
    return count;
  }

  public long getTaskCount() {
    return getCompletedTaskCount() + getActiveCount() + queue.size();
  }

  @Override
  public String toString() {
    return getClass().getName() + "@" + Integer.toHexString(hashCode()) + "["
        + (state == RUNNING ? "Running" : terminated ? "Terminated" : "Shutting down") + ", pool size = "
        + workers.size() + ", active threads = " + getActiveCount() + ", queued tasks = " + queue.size()
        + ", completed tasks = " + getCompletedTaskCount() + "]";
  }

  /** Refuses the work with an error. */
  public static class AbortPolicy implements RejectedExecutionHandler {
    @Override
    public void rejectedExecution(Runnable work, ThreadPoolExecutor executor) {
      throw new RejectedExecutionException("Task " + work + " rejected from " + executor);
    }
  }

  /** Runs the work in the thread that gives it. */
  public static class CallerRunsPolicy implements RejectedExecutionHandler {
    @Override
    public void rejectedExecution(Runnable work, ThreadPoolExecutor executor) {
      if (!executor.isShutdown()) work.run();
    }
  }

  /** Forgets the work. */
  public static class DiscardPolicy implements RejectedExecutionHandler {
    @Override
    public void rejectedExecution(Runnable work, ThreadPoolExecutor executor) {}
  }

  /** Forgets the work that waits longest. */
  public static class DiscardOldestPolicy implements RejectedExecutionHandler {
    @Override
    public void rejectedExecution(Runnable work, ThreadPoolExecutor executor) {
      if (!executor.isShutdown()) {
        executor.getQueue().poll();
        executor.execute(work);
      }
    }
  }
}
