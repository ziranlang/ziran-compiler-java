package java.util.concurrent;

import java.util.ArrayList;
import java.util.List;

/** An executor whose work waits for its time. */
public class ScheduledThreadPoolExecutor extends ThreadPoolExecutor implements ScheduledExecutorService {
  private static long planned;

  private boolean delayedLater = true, repeatedLater, removes;

  public ScheduledThreadPoolExecutor(int core) {
    this(core, Executors.defaultThreadFactory(), new AbortPolicy());
  }

  public ScheduledThreadPoolExecutor(int core, ThreadFactory factory) {
    this(core, factory, new AbortPolicy());
  }

  public ScheduledThreadPoolExecutor(int core, RejectedExecutionHandler handler) {
    this(core, Executors.defaultThreadFactory(), handler);
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  public ScheduledThreadPoolExecutor(int core, ThreadFactory factory, RejectedExecutionHandler handler) {
    super(core, Integer.MAX_VALUE, 10, TimeUnit.MILLISECONDS, (BlockingQueue) new DelayQueue(), factory, handler);
  }

  /** Work with a time in nanoseconds. PERIOD is 0 for work that runs once, and negative for a pause. */
  private final class Planned<V> extends FutureTask<V> implements ScheduledFuture<V> {
    private final long number = planned++, period;
    private long time;

    Planned(Callable<V> work, long time, long period) {
      super(work);
      this.time = time;
      this.period = period;
    }

    @Override
    public long getDelay(TimeUnit unit) {
      return unit.convert(time - System.nanoTime(), TimeUnit.NANOSECONDS);
    }

    @Override
    public int compareTo(Delayed other) {
      if (other instanceof Planned) {
        Planned<?> next = (Planned<?>) other;
        return time != next.time ? (time < next.time ? -1 : 1) : Long.compare(number, next.number);
      }
      return Long.compare(getDelay(TimeUnit.NANOSECONDS), other.getDelay(TimeUnit.NANOSECONDS));
    }

    @Override
    public boolean cancel(boolean interrupt) {
      boolean cancelled = super.cancel(interrupt);
      if (cancelled && removes) ScheduledThreadPoolExecutor.this.remove(this);
      return cancelled;
    }

    @Override
    public void run() {
      if (isShutdown() && !(period == 0 ? delayedLater : repeatedLater)) {
        cancel(false);
      } else if (period == 0) {
        super.run();
      } else if (runAndReset()) {
        time = period > 0 ? time + period : System.nanoTime() - period;
        if (!isShutdown() || repeatedLater) {
          getQueue().add(this);
          ensure();
        }
      }
    }
  }

  private <V> ScheduledFuture<V> plan(Callable<V> work, long delay, long period, TimeUnit unit) {
    Planned<V> task =
        new Planned<V>(work, System.nanoTime() + unit.toNanos(Math.max(0, delay)), unit.toNanos(period));
    plan(task);
    return task;
  }

  @Override
  public ScheduledFuture<?> schedule(Runnable work, long delay, TimeUnit unit) {
    return plan(Executors.callable(work, null), delay, 0, unit);
  }

  @Override
  public <V> ScheduledFuture<V> schedule(Callable<V> work, long delay, TimeUnit unit) {
    if (work == null) throw new NullPointerException();
    return plan(work, delay, 0, unit);
  }

  @Override
  public ScheduledFuture<?> scheduleAtFixedRate(Runnable work, long delay, long period, TimeUnit unit) {
    if (period <= 0) throw new IllegalArgumentException();
    return plan(Executors.callable(work, null), delay, period, unit);
  }

  @Override
  public ScheduledFuture<?> scheduleWithFixedDelay(Runnable work, long delay, long pause, TimeUnit unit) {
    if (pause <= 0) throw new IllegalArgumentException();
    return plan(Executors.callable(work, null), delay, -pause, unit);
  }

  @Override
  public void execute(Runnable work) {
    schedule(work, 0, TimeUnit.NANOSECONDS);
  }

  @Override
  public <T> Future<T> submit(Callable<T> work) {
    return schedule(work, 0, TimeUnit.NANOSECONDS);
  }

  @Override
  public Future<?> submit(Runnable work) {
    return schedule(work, 0, TimeUnit.NANOSECONDS);
  }

  @Override
  public <T> Future<T> submit(Runnable work, T result) {
    return schedule(Executors.callable(work, result), 0, TimeUnit.NANOSECONDS);
  }

  /** Forgets what may not run after the shutdown. */
  @Override
  void onShutdown() {
    List<Object> waiting = new ArrayList<>(getQueue());
    for (Object each : waiting) {
      Planned<?> task = (Planned<?>) each;
      if (!(task.period == 0 ? delayedLater : repeatedLater) || task.isCancelled()) {
        getQueue().remove(task);
        task.cancel(false);
      }
    }
  }

  public void setExecuteExistingDelayedTasksAfterShutdownPolicy(boolean value) {
    delayedLater = value;
    if (!value && isShutdown()) onShutdown();
  }

  public boolean getExecuteExistingDelayedTasksAfterShutdownPolicy() {
    return delayedLater;
  }

  public void setContinueExistingPeriodicTasksAfterShutdownPolicy(boolean value) {
    repeatedLater = value;
    if (!value && isShutdown()) onShutdown();
  }

  public boolean getContinueExistingPeriodicTasksAfterShutdownPolicy() {
    return repeatedLater;
  }

  public void setRemoveOnCancelPolicy(boolean value) {
    removes = value;
  }

  public boolean getRemoveOnCancelPolicy() {
    return removes;
  }
}
