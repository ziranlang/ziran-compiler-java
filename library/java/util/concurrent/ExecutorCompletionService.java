package java.util.concurrent;

/** Gives the futures of its work in the order in which they end. */
public class ExecutorCompletionService<V> implements CompletionService<V> {
  private final Executor executor;
  private final BlockingQueue<Future<V>> ended;

  public ExecutorCompletionService(Executor executor) {
    this(executor, new LinkedBlockingQueue<Future<V>>());
  }

  public ExecutorCompletionService(Executor executor, BlockingQueue<Future<V>> ended) {
    if (executor == null || ended == null) throw new NullPointerException();
    this.executor = executor;
    this.ended = ended;
  }

  @Override
  public Future<V> submit(Callable<V> work) {
    FutureTask<V> task = new FutureTask<V>(work);
    return start(task);
  }

  @Override
  public Future<V> submit(Runnable work, V result) {
    FutureTask<V> task = new FutureTask<V>(work, result);
    return start(task);
  }

  private Future<V> start(FutureTask<V> task) {
    executor.execute(() -> {
      task.run();
      ended.add(task);
    });
    return task;
  }

  @Override
  public Future<V> take() throws InterruptedException {
    return ended.take();
  }

  @Override
  public Future<V> poll() {
    return ended.poll();
  }

  @Override
  public Future<V> poll(long time, TimeUnit unit) throws InterruptedException {
    return ended.poll(time, unit);
  }
}
