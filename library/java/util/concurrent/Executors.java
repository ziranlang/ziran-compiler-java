package java.util.concurrent;

import java.security.PrivilegedAction;
import java.security.PrivilegedExceptionAction;
import java.util.List;

/** Makes executors. */
public class Executors {
  private static int pools;

  private Executors() {}

  private static final class Factory implements ThreadFactory {
    private final String name = "pool-" + ++pools + "-thread-";
    private int threads;

    @Override
    public Thread newThread(Runnable work) {
      return new Thread(work, name + ++threads);
    }
  }

  public static ThreadFactory defaultThreadFactory() {
    return new Factory();
  }

  public static <T> Callable<T> callable(Runnable work, T result) {
    if (work == null) throw new NullPointerException();
    return () -> {
      work.run();
      return result;
    };
  }

  public static Callable<Object> callable(Runnable work) {
    return callable(work, null);
  }

  public static Callable<Object> callable(PrivilegedAction<?> work) {
    if (work == null) throw new NullPointerException();
    return () -> work.run();
  }

  public static Callable<Object> callable(PrivilegedExceptionAction<?> work) {
    if (work == null) throw new NullPointerException();
    return () -> work.run();
  }

  /** Only the methods of the interface, and not those of the class behind it. */
  private static class Plain extends AbstractExecutorService {
    private final ExecutorService executor;

    Plain(ExecutorService executor) {
      this.executor = executor;
    }

    public void execute(Runnable work) {
      executor.execute(work);
    }

    public void shutdown() {
      executor.shutdown();
    }

    public List<Runnable> shutdownNow() {
      return executor.shutdownNow();
    }

    public boolean isShutdown() {
      return executor.isShutdown();
    }

    public boolean isTerminated() {
      return executor.isTerminated();
    }

    public boolean awaitTermination(long time, TimeUnit unit) throws InterruptedException {
      return executor.awaitTermination(time, unit);
    }
  }

  private static class PlainScheduled extends Plain implements ScheduledExecutorService {
    private final ScheduledExecutorService planner;

    PlainScheduled(ScheduledExecutorService planner) {
      super(planner);
      this.planner = planner;
    }

    public ScheduledFuture<?> schedule(Runnable work, long delay, TimeUnit unit) {
      return planner.schedule(work, delay, unit);
    }

    public <V> ScheduledFuture<V> schedule(Callable<V> work, long delay, TimeUnit unit) {
      return planner.schedule(work, delay, unit);
    }

    public ScheduledFuture<?> scheduleAtFixedRate(Runnable work, long delay, long period, TimeUnit unit) {
      return planner.scheduleAtFixedRate(work, delay, period, unit);
    }

    public ScheduledFuture<?> scheduleWithFixedDelay(Runnable work, long delay, long pause, TimeUnit unit) {
      return planner.scheduleWithFixedDelay(work, delay, pause, unit);
    }
  }

  public static ExecutorService unconfigurableExecutorService(ExecutorService executor) {
    if (executor == null) throw new NullPointerException();
    return new Plain(executor);
  }

  public static ScheduledExecutorService unconfigurableScheduledExecutorService(
      ScheduledExecutorService executor) {
    if (executor == null) throw new NullPointerException();
    return new PlainScheduled(executor);
  }

  public static ExecutorService newFixedThreadPool(int threads) {
    return newFixedThreadPool(threads, defaultThreadFactory());
  }

  public static ExecutorService newFixedThreadPool(int threads, ThreadFactory factory) {
    return new ThreadPoolExecutor(
        threads, threads, 0, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<Runnable>(), factory);
  }

  public static ExecutorService newSingleThreadExecutor() {
    return newFixedThreadPool(1);
  }

  public static ExecutorService newSingleThreadExecutor(ThreadFactory factory) {
    return newFixedThreadPool(1, factory);
  }

  public static ExecutorService newCachedThreadPool() {
    return newCachedThreadPool(defaultThreadFactory());
  }

  public static ExecutorService newCachedThreadPool(ThreadFactory factory) {
    return new ThreadPoolExecutor(
        0, Integer.MAX_VALUE, 60, TimeUnit.SECONDS, new SynchronousQueue<Runnable>(), factory);
  }

  public static ExecutorService newWorkStealingPool() {
    return new ForkJoinPool();
  }

  public static ExecutorService newWorkStealingPool(int threads) {
    return new ForkJoinPool(threads);
  }

  public static ExecutorService newThreadPerTaskExecutor(ThreadFactory factory) {
    return newCachedThreadPool(factory);
  }

  public static ExecutorService newVirtualThreadPerTaskExecutor() {
    return newCachedThreadPool(work -> {
      Thread thread = new Thread(work, "");
      thread.setDaemon(true);
      return thread;
    });
  }

  public static ScheduledExecutorService newScheduledThreadPool(int threads) {
    return new ScheduledThreadPoolExecutor(threads);
  }

  public static ScheduledExecutorService newScheduledThreadPool(int threads, ThreadFactory factory) {
    return new ScheduledThreadPoolExecutor(threads, factory);
  }

  public static ScheduledExecutorService newSingleThreadScheduledExecutor() {
    return new ScheduledThreadPoolExecutor(1);
  }

  public static ScheduledExecutorService newSingleThreadScheduledExecutor(ThreadFactory factory) {
    return new ScheduledThreadPoolExecutor(1, factory);
  }
}
