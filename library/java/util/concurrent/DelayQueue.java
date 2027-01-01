package java.util.concurrent;

import java.lang.Turn;
import java.util.Collection;
import java.util.PriorityQueue;

/** Gives its values when their time has come, the earliest first. */
public class DelayQueue<E extends Delayed> extends PriorityQueue<E> implements BlockingQueue<E> {
  public DelayQueue() {
    super();
  }

  public DelayQueue(Collection<E> other) {
    super(other);
  }

  private boolean due() {
    E first = peek();
    return first != null && first.getDelay(TimeUnit.NANOSECONDS) <= 0;
  }

  @Override
  public E poll() {
    return due() ? super.poll() : null;
  }

  @Override
  public E remove() {
    E value = poll();
    if (value == null) throw new java.util.NoSuchElementException();
    return value;
  }

  @Override
  public void put(E value) {
    offer(value);
  }

  @Override
  public boolean offer(E value, long time, TimeUnit unit) {
    return offer(value);
  }

  /** Waits for the next value until the time END, unless it is 0. */
  private E next(double end) throws InterruptedException {
    Turn.checkInterrupted(null);
    while (!due() && (end == 0 || Turn.after(0) < end)) {
      E first = peek();
      double time = first == null ? end : Turn.after(first.getDelay(TimeUnit.NANOSECONDS) / 1000000.0);
      Turn.waits(() -> peek() != first, end != 0 && end < time ? end : time);
    }
    return poll();
  }

  @Override
  public E take() throws InterruptedException {
    return next(0);
  }

  @Override
  public E poll(long time, TimeUnit unit) throws InterruptedException {
    return next(unit.$end(time));
  }

  @Override
  public int remainingCapacity() {
    return Integer.MAX_VALUE;
  }
}
