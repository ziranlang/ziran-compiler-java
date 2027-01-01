package java.util.concurrent;

/** Runs work after a time, or again and again. */
public interface ScheduledExecutorService extends ExecutorService {
  ScheduledFuture<?> schedule(Runnable work, long delay, TimeUnit unit);

  <V> ScheduledFuture<V> schedule(Callable<V> work, long delay, TimeUnit unit);

  ScheduledFuture<?> scheduleAtFixedRate(Runnable work, long delay, long period, TimeUnit unit);

  ScheduledFuture<?> scheduleWithFixedDelay(Runnable work, long delay, long pause, TimeUnit unit);
}
