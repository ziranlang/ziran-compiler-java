package java.util.concurrent;

/** A thread of a ForkJoinPool. */
public class ForkJoinWorkerThread extends Thread {
  private final ForkJoinPool pool;
  int $index;

  protected ForkJoinWorkerThread(ForkJoinPool pool) {
    this(pool, true);
  }

  protected ForkJoinWorkerThread(ForkJoinPool pool, boolean keeps) {
    super("");
    if (pool == null) throw new NullPointerException();
    this.pool = pool;
    pool.$names(this);
    setDaemon(true);
  }

  public ForkJoinPool getPool() {
    return pool;
  }

  public int getPoolIndex() {
    return $index;
  }

  public int getQueuedTaskCount() {
    return (int) pool.getQueuedTaskCount();
  }

  protected void onStart() {}

  protected void onTermination(Throwable error) {}

  @Override
  public void run() {
    Throwable failure = null;
    try {
      onStart();
      pool.$work();
    } catch (Throwable error) {
      failure = error;
    }
    pool.$ends(this);
    onTermination(failure);
  }
}
