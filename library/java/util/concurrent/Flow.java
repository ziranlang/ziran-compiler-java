package java.util.concurrent;

/** Values that go from one to others, as many as those ask for. */
public final class Flow {
  private Flow() {}

  public interface Publisher<T> {
    void subscribe(Subscriber<T> subscriber);
  }

  public interface Subscriber<T> {
    void onSubscribe(Subscription subscription);

    void onNext(T item);

    void onError(Throwable error);

    void onComplete();
  }

  public interface Subscription {
    void request(long count);

    void cancel();
  }

  public interface Processor<T, R> extends Subscriber<T>, Publisher<R> {}

  public static int defaultBufferSize() {
    return 256;
  }
}
