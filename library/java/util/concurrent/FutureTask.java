package java.util.concurrent;

import java.lang.Turn;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

/** Work that runs once and keeps its result, or its error. */
public class FutureTask<V> implements RunnableFuture<V> {
  private static final int NEW = 0, DONE = 1, FAILED = 2, CANCELLED = 3;

  private final Callable<V> work;
  private V result;
  private Throwable error;
  private int state;
  private Thread runner;

  public FutureTask(Callable<V> work) {
    if (work == null) throw new NullPointerException();
    this.work = work;
  }

  public FutureTask(Runnable work, V result) {
    this(Executors.callable(work, result));
  }

  @Override
  public boolean isCancelled() {
    return state == CANCELLED;
  }

  @Override
  public boolean isDone() {
    return state != NEW;
  }

  @Override
  public boolean cancel(boolean interrupt) {
    if (state != NEW) return false;
    state = CANCELLED;
    if (interrupt && runner != null) runner.interrupt();
    done();
    return true;
  }

  private V answer() throws ExecutionException {
    if (state == CANCELLED) throw new CancellationException();
    if (state == FAILED) throw new ExecutionException(error);
    return result;
  }

  @Override
  public V get() throws InterruptedException, ExecutionException {
    if (state == NEW) Turn.waits(() -> state != NEW, 0);
    return answer();
  }

  @Override
  public V get(long time, TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
    if (state == NEW && !Turn.waits(() -> state != NEW, unit.$end(time))) throw new TimeoutException();
    return answer();
  }

  /** Runs when the work has ended, or was cancelled. */
  protected void done() {}

  protected void set(V value) {
    if (state == NEW) {
      result = value;
      state = DONE;
      done();
    }
  }

  protected void setException(Throwable failure) {
    if (state == NEW) {
      error = failure;
      state = FAILED;
      done();
    }
  }

  @Override
  public void run() {
    if (state != NEW || runner != null) return;
    runner = Thread.currentThread();
    try {
      V value = null;
      boolean ended = false;
      try {
        value = work.call();
        ended = true;
      } catch (Throwable failure) {
        setException(failure);
      }
      if (ended) set(value);
    } finally {
      runner = null;
    }
  }

  /** Runs the work without keeping a result, so that it can run again. */
  protected boolean runAndReset() {
    if (state != NEW || runner != null) return false;
    runner = Thread.currentThread();
    try {
      work.call();
      return state == NEW;
    } catch (Throwable failure) {
      setException(failure);
      return false;
    } finally {
      runner = null;
    }
  }
}
