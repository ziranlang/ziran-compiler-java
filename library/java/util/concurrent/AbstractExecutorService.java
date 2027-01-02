package java.util.concurrent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

/** What every executor does with {@link #execute}. */
public abstract class AbstractExecutorService implements ExecutorService {
  protected <T> RunnableFuture<T> newTaskFor(Runnable work, T result) {
    return new FutureTask<T>(work, result);
  }

  protected <T> RunnableFuture<T> newTaskFor(Callable<T> work) {
    return new FutureTask<T>(work);
  }

  @Override
  public Future<?> submit(Runnable work) {
    return submit(work, null);
  }

  @Override
  public <T> Future<T> submit(Runnable work, T result) {
    if (work == null) throw new NullPointerException();
    RunnableFuture<T> task = newTaskFor(work, result);
    execute(task);
    return task;
  }

  @Override
  public <T> Future<T> submit(Callable<T> work) {
    if (work == null) throw new NullPointerException();
    RunnableFuture<T> task = newTaskFor(work);
    execute(task);
    return task;
  }

  private static <T> void cancel(List<Future<T>> tasks) {
    for (Future<T> task : tasks) task.cancel(true);
  }

  @Override
  public <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> works) throws InterruptedException {
    List<Future<T>> tasks = new ArrayList<>(works.size());
    boolean all = false;
    try {
      for (Callable<T> work : works) tasks.add(submit(work));
      for (Future<T> task : tasks) {
        try {
          task.get();
        } catch (CancellationException | ExecutionException e) {
          // The caller finds it in the future.
        }
      }
      all = true;
      return tasks;
    } finally {
      if (!all) cancel(tasks);
    }
  }

  @Override
  public <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> works, long time, TimeUnit unit)
      throws InterruptedException {
    long end = System.nanoTime() + unit.toNanos(time);
    List<Future<T>> tasks = new ArrayList<>(works.size());
    for (Callable<T> work : works) tasks.add(submit(work));
    try {
      for (Future<T> task : tasks) {
        try {
          task.get(end - System.nanoTime(), TimeUnit.NANOSECONDS);
        } catch (CancellationException | ExecutionException e) {
          // The caller finds it in the future.
        }
      }
    } catch (TimeoutException e) {
      cancel(tasks);
    }
    return tasks;
  }

  @Override
  public <T> T invokeAny(Collection<? extends Callable<T>> works) throws InterruptedException, ExecutionException {
    try {
      return any(works, false, 0);
    } catch (TimeoutException e) {
      throw new IllegalStateException(e);
    }
  }

  @Override
  public <T> T invokeAny(Collection<? extends Callable<T>> works, long time, TimeUnit unit)
      throws InterruptedException, ExecutionException, TimeoutException {
    return any(works, true, System.nanoTime() + unit.toNanos(time));
  }

  private <T> T any(Collection<? extends Callable<T>> works, boolean timed, long end)
      throws InterruptedException, ExecutionException, TimeoutException {
    if (works.isEmpty()) throw new IllegalArgumentException();
    ExecutorCompletionService<T> ended = new ExecutorCompletionService<T>(this);
    List<Future<T>> tasks = new ArrayList<>(works.size());
    for (Callable<T> work : works) tasks.add(ended.submit(work));
    ExecutionException failure = null;
    try {
      for (int i = 0; i < tasks.size(); i++) {
        try {
          Future<T> first = timed ? ended.poll(end - System.nanoTime(), TimeUnit.NANOSECONDS) : ended.take();
          if (first == null) throw new TimeoutException();
          return first.get();
        } catch (ExecutionException e) {
          failure = e;
        }
      }
      throw failure;
    } finally {
      cancel(tasks);
    }
  }
}
