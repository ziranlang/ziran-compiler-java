package java.util.concurrent;

public interface CompletionService<V> {
  Future<V> submit(Callable<V> work);

  Future<V> submit(Runnable work, V result);

  Future<V> take() throws InterruptedException;

  Future<V> poll();

  Future<V> poll(long time, TimeUnit unit) throws InterruptedException;
}
