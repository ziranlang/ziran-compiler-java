package java.util.concurrent;

/** A thread of a ForkJoinPool. */
public class ForkJoinWorkerThread extends Thread {
  private final ForkJoinPool pool;

  protected ForkJoinWorkerThread(ForkJoinPool pool) {
    if (pool == null) throw new NullPointerException();
    this.pool = pool;
    setDaemon(true);
  }

  public ForkJoinPool getPool() {
    return pool;
  }

  public int getPoolIndex() {
    return 0;
  }

  protected void onStart() {}

  protected void onTermination(Throwable error) {}
}
