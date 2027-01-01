package java.util.concurrent;

import java.util.Collection;
import java.util.Queue;

/** A queue whose readers wait for values, and whose writers wait for room. */
public interface BlockingQueue<E> extends Queue<E> {
  void put(E value) throws InterruptedException;

  boolean offer(E value, long time, TimeUnit unit) throws InterruptedException;

  E take() throws InterruptedException;

  E poll(long time, TimeUnit unit) throws InterruptedException;

  int remainingCapacity();

  default int drainTo(Collection<? super E> other) {
    return drainTo(other, Integer.MAX_VALUE);
  }

  default int drainTo(Collection<? super E> other, int most) {
    if (other == null) throw new NullPointerException();
    if (other == this) throw new IllegalArgumentException();
    int count = 0;
    for (E value; count < most && (value = poll()) != null; count++) other.add(value);
    return count;
  }
}
