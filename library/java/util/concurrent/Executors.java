package java.util.concurrent;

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
