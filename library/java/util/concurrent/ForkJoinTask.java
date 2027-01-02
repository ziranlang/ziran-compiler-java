package java.util.concurrent;

import java.lang.Turn;
import java.util.Collection;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

/** Work that can be divided. The thread that joins a task runs it, unless another has begun. */
public abstract class ForkJoinTask<V> implements Future<V> {
  private static final int $DONE = 1, $FAILED = 2, $CANCELLED = 3;

  private int $state;
  private boolean $begun;
  /** Whether a pool has this, so that a thread of it does the work. */
  boolean $submitted;
  private Throwable $error;
  private short $tag;

  protected ForkJoinTask() {}

  public abstract V getRawResult();

  protected abstract void setRawResult(V value);

  /** Does the work. Answers whether the task has ended then. */
  protected abstract boolean exec();

  /** Does the work in this thread, if no thread has begun it. */
  final void $run() {
    if ($begun || $state != 0) return;
    $begun = true;
    boolean ended = false;
    try {
      ended = exec();
    } catch (Throwable error) {
      completeExceptionally(error);
    }
    if (ended && $state == 0) $state = $DONE;
  }

  private static RuntimeException $unchecked(Throwable error) {
    if (error instanceof Error) throw (Error) error;
    return error instanceof RuntimeException ? (RuntimeException) error : new RuntimeException(error);
  }

  private V $answer() {
    if ($state == $CANCELLED) throw new CancellationException();
    if ($state == $FAILED) throw $unchecked($error);
    return getRawResult();
  }

  private V $checked() throws ExecutionException {
    if ($state == $CANCELLED) throw new CancellationException();
    if ($state == $FAILED) throw new ExecutionException($error);
    return getRawResult();
  }

  /** Runs this, and then other forked tasks until this has ended. */
  private void $help() {
    ForkJoinPool pool = ForkJoinPool.$current();
    pool.$withdraw(this);
    if (!$submitted) $run();
    while ($state == 0 && pool.$runForked()) {}
  }

  public final ForkJoinTask<V> fork() {
    ForkJoinPool.$current().$fork(this);
    return this;
  }

  public final V join() {
    quietlyJoin();
    return $answer();
  }

  public final V invoke() {
    quietlyJoin();
    return $answer();
  }

  public final void quietlyInvoke() {
    quietlyJoin();
  }

  public final void quietlyJoin() {
    $help();
    if ($state == 0) Turn.await(() -> $state != 0, 0);
  }

  public final boolean quietlyJoin(long time, TimeUnit unit) throws InterruptedException {
    $help();
    return Turn.waits(() -> $state != 0, unit.$end(time));
  }

  public final boolean quietlyJoinUninterruptibly(long time, TimeUnit unit) {
    $help();
    if ($state == 0) Turn.await(() -> $state != 0, unit.$end(time));
    return $state != 0;
  }

  @Override
  public final V get() throws InterruptedException, ExecutionException {
    $help();
    if ($state == 0) Turn.waits(() -> $state != 0, 0);
    return $checked();
  }

  @Override
  public final V get(long time, TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
    $help();
    if ($state == 0 && !Turn.waits(() -> $state != 0, unit.$end(time))) throw new TimeoutException();
    return $checked();
  }

  @Override
  public boolean cancel(boolean interrupt) {
    if ($state == 0) $state = $CANCELLED;
    return $state == $CANCELLED;
  }

  @Override
  public final boolean isDone() {
    return $state != 0;
  }

  @Override
  public final boolean isCancelled() {
    return $state == $CANCELLED;
  }

  public final boolean isCompletedNormally() {
    return $state == $DONE;
  }

  public final boolean isCompletedAbnormally() {
    return $state > $DONE;
  }

  public final Throwable getException() {
    return $state == $CANCELLED ? new CancellationException() : $error;
  }

  /** Ends this with ERROR. Answers whether it had not ended. */
  boolean $fails(Throwable error) {
    if ($state != 0) return false;
    $error = error;
    $state = $FAILED;
    return true;
  }

  public void completeExceptionally(Throwable error) {
    $fails(error instanceof RuntimeException || error instanceof Error ? error : new RuntimeException(error));
  }

  public void complete(V value) {
    try {
      setRawResult(value);
    } catch (Throwable error) {
      completeExceptionally(error);
      return;
    }
    quietlyComplete();
  }

  public final void quietlyComplete() {
    if ($state == 0) $state = $DONE;
  }

  public void reinitialize() {
    $state = 0;
    $begun = $submitted = false;
    $error = null;
  }

  public boolean tryUnfork() {
    return ForkJoinPool.$current().$withdraw(this);
  }

  public static void helpQuiesce() {
    while (ForkJoinPool.$current().$runForked()) {}
  }

  public static ForkJoinPool getPool() {
    Thread self = Thread.currentThread();
    return self instanceof ForkJoinWorkerThread ? ((ForkJoinWorkerThread) self).getPool() : null;
  }

  public static boolean inForkJoinPool() {
    return Thread.currentThread() instanceof ForkJoinWorkerThread;
  }

  public static int getQueuedTaskCount() {
    return (int) ForkJoinPool.$current().getQueuedTaskCount();
  }

  public static int getSurplusQueuedTaskCount() {
    return getQueuedTaskCount();
  }

  public final short getForkJoinTaskTag() {
    return $tag;
  }

  public final short setForkJoinTaskTag(short tag) {
    short old = $tag;
    $tag = tag;
    return old;
  }

  public final boolean compareAndSetForkJoinTaskTag(short expected, short tag) {
    if ($tag != expected) return false;
    $tag = tag;
    return true;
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

  public static ForkJoinTask<?> adapt(Runnable work) {
    return new Adapted<Object>(Executors.callable(work, null));
  }

  public static <T> ForkJoinTask<T> adapt(Runnable work, T result) {
    return new Adapted<T>(Executors.callable(work, result));
  }

  public static <T> ForkJoinTask<T> adapt(Callable<T> work) {
    return new Adapted<T>(work);
  }

  public static <T> ForkJoinTask<T> adaptInterruptible(Callable<T> work) {
    return new Adapted<T>(work);
  }

  /** The task of something that has nothing to do with tasks. */
  static final class Adapted<T> extends ForkJoinTask<T> implements RunnableFuture<T> {
    private final Callable<T> work;
    private T result;

    Adapted(Callable<T> work) {
      if (work == null) throw new NullPointerException();
      this.work = work;
    }

    public T getRawResult() {
      return result;
    }

    public void setRawResult(T value) {
      result = value;
    }

    protected boolean exec() {
      try {
        result = work.call();
        return true;
      } catch (RuntimeException error) {
        throw error;
      } catch (Exception error) {
        throw new RuntimeException(error);
      }
    }

    public void run() {
      invoke();
    }
  }
}
