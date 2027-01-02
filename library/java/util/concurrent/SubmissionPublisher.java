package java.util.concurrent;

import java.lang.Turn;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

/** Gives each subscriber the values in their order, on a thread of the executor. */
public class SubmissionPublisher<T> implements Flow.Publisher<T>, AutoCloseable {
  /** What one subscriber still gets. */
  private static class Line<T> implements Flow.Subscription, Runnable {
    final SubmissionPublisher<T> from;
    final Flow.Subscriber<T> to;
    final ArrayDeque<T> items = new ArrayDeque<T>();
    long wanted;
    boolean begun, running, ends, over;
    Throwable error;

    Line(SubmissionPublisher<T> from, Flow.Subscriber<T> to) {
      this.from = from;
      this.to = to;
    }

    public void request(long count) {
      if (over) return;
      if (count <= 0) {
        fail(new IllegalArgumentException("non-positive subscription request"));
        return;
      }
      wanted += count;
      go();
    }

    public void cancel() {
      over = true;
      items.clear();
      from.lines.remove(this);
    }

    void fail(Throwable error) {
      this.error = error;
      ends = true;
      items.clear();
      go();
    }

    void go() {
      if (running || over) return;
      if (begun && !(items.size() > 0 && wanted > 0) && !(ends && items.size() == 0)) return;
      running = true;
      from.executor.execute(this);
    }

    public void run() {
      try {
        if (!begun) {
          begun = true;
          to.onSubscribe(this);
        }
        while (!over && wanted > 0 && items.size() > 0) {
          wanted--;
          to.onNext(items.pollFirst());
        }
        if (!over && ends && items.size() == 0) {
          cancel();
          if (error != null) to.onError(error);
          else to.onComplete();
        }
      } catch (Throwable thrown) {
        if (!over) {
          cancel();
          if (from.handler != null) from.handler.accept(to, thrown);
          to.onError(thrown);
        }
      } finally {
        running = false;
        go();
      }
    }
  }

  private final Executor executor;
  private final int capacity;
  private final BiConsumer<Flow.Subscriber<T>, Throwable> handler;
  final List<Line<T>> lines = new ArrayList<Line<T>>();
  private boolean closed;
  private Throwable error;

  public SubmissionPublisher() {
    this(ForkJoinPool.commonPool(), Flow.defaultBufferSize(), null);
  }

  public SubmissionPublisher(Executor executor, int capacity) {
    this(executor, capacity, null);
  }

  public SubmissionPublisher(Executor executor, int capacity,
      BiConsumer<Flow.Subscriber<T>, Throwable> handler) {
    if (executor == null) throw new NullPointerException();
    if (capacity <= 0) throw new IllegalArgumentException("capacity must be positive");
    int size = 1;
    while (size < capacity && size < 1 << 30) size <<= 1;
    this.executor = executor;
    this.capacity = size;
    this.handler = handler;
  }

  public void subscribe(Flow.Subscriber<T> subscriber) {
    if (subscriber == null) throw new NullPointerException();
    Line<T> line = new Line<T>(this, subscriber);
    for (Line<T> other : lines) {
      if (other.to.equals(subscriber)) {
        other.fail(new IllegalStateException("Duplicate subscribe"));
        return;
      }
    }
    lines.add(line);
    line.error = error;
    line.ends = closed;
    line.go();
  }

  /** Waits for room until the time UNTIL, or for ever if it is 0. */
  private int give(T item, double until, boolean waits, BiPredicate<Flow.Subscriber<T>, T> drops) {
    if (item == null) throw new NullPointerException();
    if (closed) throw new IllegalStateException("Closed");
    int lag = 0;
    int dropped = 0;
    for (Line<T> line : new ArrayList<Line<T>>(lines)) {
      if (waits && line.items.size() >= capacity) {
        Turn.await(() -> line.over || line.items.size() < capacity, until);
      }
      if (line.over) continue;
      if (line.items.size() >= capacity) {
        if (drops == null || !drops.test(line.to, item) || line.items.size() >= capacity) {
          dropped++;
          continue;
        }
      }
      line.items.addLast(item);
      lag = Math.max(lag, line.items.size());
      line.go();
    }
    return dropped > 0 ? -dropped : lag;
  }

  public int submit(T item) {
    return give(item, 0, true, null);
  }

  public int offer(T item, BiPredicate<Flow.Subscriber<T>, T> drops) {
    return give(item, 0, false, drops);
  }

  public int offer(T item, long time, TimeUnit unit, BiPredicate<Flow.Subscriber<T>, T> drops) {
    return give(item, unit.$end(time), true, drops);
  }

  public void close() {
    if (closed) return;
    closed = true;
    for (Line<T> line : new ArrayList<Line<T>>(lines)) {
      line.ends = true;
      line.go();
    }
  }

  public void closeExceptionally(Throwable error) {
    if (error == null) throw new NullPointerException();
    if (closed) return;
    closed = true;
    this.error = error;
    for (Line<T> line : new ArrayList<Line<T>>(lines)) line.fail(error);
  }

  public boolean isClosed() {
    return closed;
  }

  public Throwable getClosedException() {
    return error;
  }

  public boolean hasSubscribers() {
    return !lines.isEmpty();
  }

  public int getNumberOfSubscribers() {
    return lines.size();
  }

  public Executor getExecutor() {
    return executor;
  }

  public int getMaxBufferCapacity() {
    return capacity;
  }

  public List<Flow.Subscriber<T>> getSubscribers() {
    List<Flow.Subscriber<T>> all = new ArrayList<Flow.Subscriber<T>>();
    for (Line<T> line : lines) all.add(line.to);
    return all;
  }

  public boolean isSubscribed(Flow.Subscriber<T> subscriber) {
    if (subscriber == null) throw new NullPointerException();
    return !closed && getSubscribers().contains(subscriber);
  }

  public long estimateMinimumDemand() {
    long least = 0;
    boolean any = false;
    for (Line<T> line : lines) {
      long open = line.wanted - line.items.size();
      if (!any || open < least) least = open;
      any = true;
    }
    return least;
  }

  public int estimateMaximumLag() {
    int most = 0;
    for (Line<T> line : lines) most = Math.max(most, line.items.size());
    return most;
  }

  public CompletableFuture<Void> consume(Consumer<T> action) {
    if (action == null) throw new NullPointerException();
    CompletableFuture<Void> end = new CompletableFuture<Void>();
    subscribe(new Flow.Subscriber<T>() {
      private Flow.Subscription subscription;

      public void onSubscribe(Flow.Subscription subscription) {
        this.subscription = subscription;
        end.whenComplete((value, error) -> subscription.cancel());
        if (!end.isDone()) subscription.request(Long.MAX_VALUE);
      }

      public void onNext(T item) {
        try {
          action.accept(item);
        } catch (Throwable thrown) {
          subscription.cancel();
          end.completeExceptionally(thrown);
        }
      }

      public void onError(Throwable error) {
        end.completeExceptionally(error);
      }

      public void onComplete() {
        end.complete(null);
      }
    });
    return end;
  }
}
