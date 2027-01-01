package java.util.concurrent;

import java.util.Collection;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;

/** Work that can be divided. The thread that joins a task runs it, unless it has run. */
public abstract class ForkJoinTask<V> extends FutureTask<V> {
  private static final Callable<Object> NOTHING = () -> null;

  @SuppressWarnings("unchecked")
  protected ForkJoinTask() {
    super((Callable<V>) NOTHING);
  }

  abstract V $compute();

  @Override
  public void run() {
    if (isDone()) return;
    try {
      set($compute());
    } catch (Throwable error) {
      setException(error);
    }
  }

  public final ForkJoinTask<V> fork() {
    return this;
  }

  public final V join() {
    run();
    try {
      return get();
    } catch (ExecutionException e) {
      throw $unchecked(e.getCause());
    } catch (InterruptedException e) {
      throw new CancellationException();
    }
  }

  private static RuntimeException $unchecked(Throwable error) {
    if (error instanceof Error) throw (Error) error;
    return error instanceof RuntimeException ? (RuntimeException) error : new RuntimeException(error);
  }

  public final V invoke() {
    return join();
  }

  public final V getRawResult() {
    return isDone() ? join() : null;
  }

  public final boolean isCompletedNormally() {
    return isDone() && state() == Future.State.SUCCESS;
  }

  public final boolean isCompletedAbnormally() {
    return isDone() && state() != Future.State.SUCCESS;
  }

  public static void invokeAll(ForkJoinTask<?> first, ForkJoinTask<?> second) {
    first.join();
    second.join();
  }

  public static void invokeAll(ForkJoinTask<?>... tasks) {
    for (ForkJoinTask<?> task : tasks) task.join();
  }

  public static <T extends ForkJoinTask<?>> Collection<T> invokeAll(Collection<T> tasks) {
    for (T task : tasks) task.join();
    return tasks;
  }
}
