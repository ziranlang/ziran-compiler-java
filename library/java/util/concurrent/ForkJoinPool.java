package java.util.concurrent;

import java.lang.Turn;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.RejectedExecutionException;

/** Threads for tasks that divide their work. A thread that joins a task helps with others. */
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

  private static final class Worker extends ForkJoinWorkerThread {
    Worker(ForkJoinPool pool) {
      super(pool);
    }
  }

  public static final ForkJoinWorkerThreadFactory defaultForkJoinWorkerThreadFactory = pool -> new Worker(pool);

  private static ForkJoinPool common;
  private static int pools;

  private int parallelism;
  private final boolean shared;
  private final boolean async;
  private final ForkJoinWorkerThreadFactory factory;
  private final Thread.UncaughtExceptionHandler handler;
  private final String name;
  private final List<Thread> threads = new ArrayList<Thread>();
  private final ArrayDeque<ForkJoinTask<?>> submitted = new ArrayDeque<ForkJoinTask<?>>();
  private final ArrayDeque<ForkJoinTask<?>> forked = new ArrayDeque<ForkJoinTask<?>>();
  private int made, idle;
  private long stolen;
  private boolean shutdown;

  public ForkJoinPool() {
    this(Runtime.getRuntime().availableProcessors());
  }

  public ForkJoinPool(int parallelism) {
    this(parallelism, defaultForkJoinWorkerThreadFactory, null, false, false);
  }

  public ForkJoinPool(int parallelism, ForkJoinWorkerThreadFactory factory,
      Thread.UncaughtExceptionHandler handler, boolean async) {
    this(parallelism, factory, handler, async, false);
  }

  private ForkJoinPool(int parallelism, ForkJoinWorkerThreadFactory factory,
      Thread.UncaughtExceptionHandler handler, boolean async, boolean shared) {
    if (factory == null) throw new NullPointerException();
    if (parallelism <= 0) throw new IllegalArgumentException();
    this.parallelism = parallelism;
    this.factory = factory;
    this.handler = handler;
    this.async = async;
    this.shared = shared;
    name = shared ? "ForkJoinPool.commonPool-worker-" : "ForkJoinPool-" + ++pools + "-worker-";
  }

  public static ForkJoinPool commonPool() {
    if (common == null) {
      common = new ForkJoinPool(Runtime.getRuntime().availableProcessors(),
          defaultForkJoinWorkerThreadFactory, null, true, true);
    }
    return common;
  }

  /** The pool of this thread. A thread of no pool uses the common one. */
  static ForkJoinPool $current() {
    Thread self = Thread.currentThread();
    return self instanceof ForkJoinWorkerThread ? ((ForkJoinWorkerThread) self).getPool() : commonPool();
  }

  void $names(ForkJoinWorkerThread thread) {
    thread.$index = made++;
    thread.setName(name + made);
  }

  /** Sees to it that a thread waits for tasks. The common pool has as many as it takes. */
  private void call() {
    if (idle > 0 || (!shared && threads.size() >= parallelism)) return;
    ForkJoinWorkerThread thread = factory.newThread(this);
    if (thread == null) return;
    idle++;
    if (handler != null) thread.setUncaughtExceptionHandler(handler);
    threads.add(thread);
    thread.start();
  }

  private ForkJoinTask<?> next() {
    ForkJoinTask<?> task = forked.pollFirst();
    return task == null ? submitted.pollFirst() : task;
  }

  private boolean waiting() {
    return !forked.isEmpty() || !submitted.isEmpty();
  }

  /** What each thread of the pool does, until nothing came for a minute. */
  void $work() {
    for (;;) {
      if (!waiting() && !shutdown) Turn.await(() -> waiting() || shutdown, Turn.after(60000));
      ForkJoinTask<?> task = next();
      if (task == null) return;
      idle--;
      if (waiting()) call();
      stolen++;
      task.$run();
      idle++;
    }
  }

  void $ends(Thread thread) {
    idle--;
    threads.remove(thread);
  }

  void $fork(ForkJoinTask<?> task) {
    forked.addLast(task);
    call();
  }

  /** Takes back the task that was forked last, if it is TASK. */
  boolean $withdraw(ForkJoinTask<?> task) {
    if (forked.peekLast() != task) return false;
    forked.pollLast();
    return true;
  }

  /** Runs the task that was forked last. Answers whether there was one. */
  boolean $runForked() {
    ForkJoinTask<?> task = forked.pollLast();
    if (task == null) return false;
    task.$run();
    return true;
  }

  private void add(ForkJoinTask<?> task) {
    if (task == null) throw new NullPointerException();
    if (shutdown) throw new RejectedExecutionException();
    task.$submitted = true;
    submitted.addLast(task);
    call();
  }

  @Override
  public void execute(Runnable work) {
    if (work == null) throw new NullPointerException();
    add(ForkJoinTask.adapt(() -> {
      try {
        work.run();
      } catch (Throwable error) {
        Thread self = Thread.currentThread();
        self.getUncaughtExceptionHandler().uncaughtException(self, error);
      }
    }));
  }

  public void execute(ForkJoinTask<?> task) {
    add(task);
  }

  public <T> ForkJoinTask<T> submit(ForkJoinTask<T> task) {
    add(task);
    return task;
  }

  @Override
  public <T> ForkJoinTask<T> submit(Callable<T> work) {
    return submit(ForkJoinTask.adapt(work));
  }

  @Override
  public <T> ForkJoinTask<T> submit(Runnable work, T result) {
    return submit(ForkJoinTask.adapt(work, result));
  }

  @Override
  public ForkJoinTask<?> submit(Runnable work) {
    return submit(ForkJoinTask.adapt(work));
  }

  public <T> ForkJoinTask<T> externalSubmit(ForkJoinTask<T> task) {
    return submit(task);
  }

  public <T> ForkJoinTask<T> lazySubmit(ForkJoinTask<T> task) {
    return submit(task);
  }

  public <T> T invoke(ForkJoinTask<T> task) {
    add(task);
    Turn.await(() -> task.isDone(), 0);
    return task.join();
  }

  public int getParallelism() {
    return parallelism;
  }

  public int setParallelism(int size) {
    if (size <= 0) throw new IllegalArgumentException();
    if (shared) throw new UnsupportedOperationException();
    int old = parallelism;
    parallelism = size;
    return old;
  }

  public static int getCommonPoolParallelism() {
    return commonPool().parallelism;
  }

  public int getPoolSize() {
    return threads.size();
  }

  public boolean getAsyncMode() {
    return async;
  }

  public ForkJoinWorkerThreadFactory getFactory() {
    return factory;
  }

  public Thread.UncaughtExceptionHandler getUncaughtExceptionHandler() {
    return handler;
  }

  public int getRunningThreadCount() {
    return threads.size() - idle;
  }

  public int getActiveThreadCount() {
    return threads.size() - idle;
  }

  public long getStealCount() {
    return stolen;
  }

  public long getQueuedTaskCount() {
    return forked.size();
  }

  public int getQueuedSubmissionCount() {
    return submitted.size();
  }

  public boolean hasQueuedSubmissions() {
    return !submitted.isEmpty();
  }

  public boolean isQuiescent() {
    return threads.size() == idle && !waiting();
  }

  @Override
  public void shutdown() {
    shutdown = !shared;
  }

  @Override
  public List<Runnable> shutdownNow() {
    shutdown();
    if (shutdown) {
      for (ForkJoinTask<?> task : submitted) task.cancel(false);
      for (ForkJoinTask<?> task : forked) task.cancel(false);
      submitted.clear();
      forked.clear();
      for (Thread thread : threads) thread.interrupt();
    }
    return new ArrayList<Runnable>();
  }

  @Override
  public boolean isShutdown() {
    return shutdown;
  }

  public boolean isTerminating() {
    return shutdown && !isTerminated();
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
    while ($current() == this && $runForked()) {}
    Turn.await(() -> isQuiescent(), unit.$end(time));
    return isQuiescent();
  }

  @Override
  public void close() {
    if (!shared) super.close();
  }

  public static void managedBlock(ManagedBlocker blocker) throws InterruptedException {
    while (!blocker.isReleasable() && !blocker.block()) {}
  }
}
