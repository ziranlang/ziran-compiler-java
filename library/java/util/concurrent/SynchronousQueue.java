package java.util.concurrent;

import java.lang.Turn;
import java.util.ArrayDeque;

/** Has no room: a writer gives its value to a reader that waits for it. */
public class SynchronousQueue<E> extends ArrayDeque<E> implements BlockingQueue<E> {
  private int readers;

  public SynchronousQueue() {
    super();
  }

  public SynchronousQueue(boolean fair) {
    super();
  }

  @Override
  public void addLast(E value) {
    if (!offer(value)) throw new IllegalStateException("Queue full");
  }

  @Override
  public boolean offer(E value) {
    if (value == null) throw new NullPointerException();
    if (readers <= super.size()) return false;
    super.addLast(value);
    return true;
  }

  private boolean give(E value, double until) throws InterruptedException {
    if (value == null) throw new NullPointerException();
    Turn.checkInterrupted(null);
    super.addLast(value);
    try {
      if (Turn.waits(() -> !holds(value), until)) return true;
      super.removeLastOccurrence(value);
      return false;
    } catch (InterruptedException e) {
      super.removeLastOccurrence(value);
      throw e;
    }
  }

  private boolean holds(E value) {
    for (E each : this) {
      if (each == value) return true;
    }
    return false;
  }

  @Override
  public void put(E value) throws InterruptedException {
    give(value, 0);
  }

  @Override
  public boolean offer(E value, long time, TimeUnit unit) throws InterruptedException {
    return give(value, unit.$end(time));
  }

  private E next(double until) throws InterruptedException {
    Turn.checkInterrupted(null);
    readers++;
    try {
      Turn.waits(() -> super.size() > 0, until);
    } finally {
      readers--;
    }
    return super.pollFirst();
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
  public E peek() {
    return null;
  }

  @Override
  public boolean isEmpty() {
    return true;
  }

  @Override
  public int size() {
    return 0;
  }

  @Override
  public int remainingCapacity() {
    return 0;
  }
}
