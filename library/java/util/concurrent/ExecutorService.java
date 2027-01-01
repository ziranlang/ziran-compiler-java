package java.util.concurrent;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.ExecutionException;

/** Runs work on threads of its own. */
public interface ExecutorService extends Executor, AutoCloseable {
  void shutdown();

  List<Runnable> shutdownNow();

  boolean isShutdown();

  boolean isTerminated();

  boolean awaitTermination(long time, TimeUnit unit) throws InterruptedException;

  <T> Future<T> submit(Callable<T> work);

  <T> Future<T> submit(Runnable work, T result);

  Future<?> submit(Runnable work);

  <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> works) throws InterruptedException;

  <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> works, long time, TimeUnit unit)
      throws InterruptedException;

  <T> T invokeAny(Collection<? extends Callable<T>> works) throws InterruptedException, ExecutionException;

  @Override
  default void close() {
    shutdown();
    boolean interrupted = false;
    while (!isTerminated()) {
      try {
        awaitTermination(1, TimeUnit.DAYS);
      } catch (InterruptedException e) {
        shutdownNow();
        interrupted = true;
      }
    }
    if (interrupted) Thread.currentThread().interrupt();
  }
}
