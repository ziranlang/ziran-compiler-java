package java.util.concurrent;

import java.util.Collection;

public class ArrayBlockingQueue<E> extends LinkedBlockingDeque<E> {
  public ArrayBlockingQueue(int capacity) {
    super(capacity);
  }

  public ArrayBlockingQueue(int capacity, boolean fair) {
    super(capacity);
  }

  public ArrayBlockingQueue(int capacity, boolean fair, Collection<E> other) {
    super(capacity);
    if (other.size() > capacity) throw new IllegalArgumentException();
    addAll(other);
  }

  @Override
  String $kind() {
    return "Queue";
  }
}
