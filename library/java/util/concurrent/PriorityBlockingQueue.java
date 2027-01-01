package java.util.concurrent;

import java.lang.Turn;
import java.util.Collection;
import java.util.Comparator;
import java.util.PriorityQueue;

/** A priority queue without a limit, whose readers wait for values. */
public class PriorityBlockingQueue<E> extends PriorityQueue<E> implements BlockingQueue<E> {
  public PriorityBlockingQueue() {
    super();
  }

  public PriorityBlockingQueue(int capacity) {
    super(capacity);
  }

  public PriorityBlockingQueue(int capacity, Comparator<E> order) {
    super(capacity, order);
  }

  public PriorityBlockingQueue(Collection<E> other) {
    super(other);
  }

  @Override
  public void put(E value) {
    offer(value);
  }

  @Override
  public boolean offer(E value, long time, TimeUnit unit) {
    return offer(value);
  }

  @Override
  public E take() throws InterruptedException {
    Turn.checkInterrupted(null);
    Turn.waits(() -> !isEmpty(), 0);
    return poll();
  }

  @Override
  public E poll(long time, TimeUnit unit) throws InterruptedException {
    Turn.checkInterrupted(null);
    Turn.waits(() -> !isEmpty(), unit.$end(time));
    return poll();
  }

  @Override
  public int remainingCapacity() {
    return Integer.MAX_VALUE;
  }
}
