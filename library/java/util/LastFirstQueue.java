package java.util;

import java.util.Objects;

/** A deque as a queue that gives the newest value first. */
class LastFirstQueue<E> extends AbstractQueue<E> {
  final Deque<E> values;

  LastFirstQueue(Deque<E> values) {
    this.values = Objects.requireNonNull(values);
  }

  public boolean add(E value) {
    values.addFirst(value);
    return true;
  }

  public boolean offer(E value) {
    return values.offerFirst(value);
  }

  public E poll() {
    return values.pollFirst();
  }

  public E remove() {
    return values.removeFirst();
  }

  public E peek() {
    return values.peekFirst();
  }

  public E element() {
    return values.getFirst();
  }

  public void clear() {
    values.clear();
  }

  public int size() {
    return values.size();
  }

  public boolean isEmpty() {
    return values.isEmpty();
  }

  public boolean contains(Object value) {
    return values.contains(value);
  }

  public boolean remove(Object value) {
    return values.remove(value);
  }

  public Iterator<E> iterator() {
    return values.iterator();
  }

  public String toString() {
    return values.toString();
  }
}
