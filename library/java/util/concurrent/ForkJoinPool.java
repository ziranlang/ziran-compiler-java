package java.util.concurrent;

import java.lang.Turn;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.RejectedExecutionException;

/** Runs every task on a thread of its own, and a forked one in the thread that joins it. */
public class ForkJoinPool extends AbstractExecutorService {
  /** Makes the threads of a pool. */
  public interface ForkJoinWorkerThreadFactory {
    ForkJoinWorkerThread newThread(ForkJoinPool pool);
  }

  /** Something that a task waits for. */
  public interface ManagedBlocker {
    boolean block() throws InterruptedException;

    boolean isReleasable();
  }

  private static ForkJoinPool common;

  private final int parallelism;
  private final boolean shared;
  private final List<Thread> threads = new ArrayList<>();
  private int started;
  private boolean shutdown;

  public ForkJoinPool() {
    this(Runtime.getRuntime().availableProcessors());
  }

  public ForkJoinPool(int parallelism) {
    this(parallelism, false);
  }

  private ForkJoinPool(int parallelism, boolean shared) {
    if (parallelism <= 0) throw new IllegalArgumentException();
    this.parallelism = parallelism;
    this.shared = shared;
  }

  public static ForkJoinPool commonPool() {
    if (common == null) common = new ForkJoinPool(Runtime.getRuntime().availableProcessors(), true);
    return common;
  }

  @Override
  public void execute(Runnable work) {
    if (work == null) throw new NullPointerException();
    if (shutdown) throw new RejectedExecutionException();
    Thread[] own = new Thread[1];
    own[0] = new Thread(() -> {
      try {
        work.run();
      } finally {
        threads.remove(own[0]);
      }
    }, (shared ? "ForkJoinPool.commonPool-worker-" : "ForkJoinPool-1-worker-") + ++started);
    own[0].setDaemon(true);
    threads.add(own[0]);
    own[0].start();
  }

  public void execute(ForkJoinTask<?> task) {
    execute((Runnable) () -> task.run());
  }

  public <T> ForkJoinTask<T> submit(ForkJoinTask<T> task) {
    execute(task);
    return task;
  }

  public <T> T invoke(ForkJoinTask<T> task) {
    return task.invoke();
  }

  public int getParallelism() {
    return parallelism;
  }

  public static int getCommonPoolParallelism() {
    return commonPool().parallelism;
  }

  @Override
  public void shutdown() {
    shutdown = !shared;
  }

  @Override
  public List<Runnable> shutdownNow() {
    shutdown();
    if (shutdown) {
      for (Thread thread : threads) thread.interrupt();
    }
    return new ArrayList<Runnable>();
  }

  @Override
  public boolean isShutdown() {
    return shutdown;
  }

  @Override
  public boolean isTerminated() {
    return shutdown && threads.isEmpty();
  }

  @Override
  public boolean awaitTermination(long time, TimeUnit unit) throws InterruptedException {
    return Turn.waits(() -> isTerminated(), unit.$end(time));
  }

  public boolean awaitQuiescence(long time, TimeUnit unit) {
    try {
      return Turn.waits(() -> threads.isEmpty(), unit.$end(time));
    } catch (InterruptedException e) {
      return false;
    }
  }

  public static void managedBlock(ManagedBlocker blocker) throws InterruptedException {
    while (!blocker.isReleasable() && !blocker.block()) {}
  }
}
