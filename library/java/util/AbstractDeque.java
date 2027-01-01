package java.util;

import java.util.NoSuchElementException;

/** The names that a deque has twice. */
abstract class AbstractDeque<E> extends AbstractCollection<E> implements Deque<E> {
  public boolean add(E value) {
    addLast(value);
    return true;
  }

  public boolean offer(E value) {
    addLast(value);
    return true;
  }

  public boolean offerFirst(E value) {
    addFirst(value);
    return true;
  }

  public boolean offerLast(E value) {
    addLast(value);
    return true;
  }

  public void push(E value) {
    addFirst(value);
  }

  public E pop() {
    return removeFirst();
  }

  public E peek() {
    return peekFirst();
  }

  public E poll() {
    return pollFirst();
  }

  public E element() {
    return getFirst();
  }

  public E remove() {
    return removeFirst();
  }

  private void filled() {
    if (size() == 0) throw new NoSuchElementException();
  }

  public E getFirst() {
    filled();
    return peekFirst();
  }

  public E getLast() {
    filled();
    return peekLast();
  }

  public E removeFirst() {
    filled();
    return pollFirst();
  }

  public E removeLast() {
    filled();
    return pollLast();
  }

  private boolean removeNext(Iterator<E> each, Object value) {
    while (each.hasNext()) {
      E next = each.next();
      if (value == null ? next == null : value.equals(next)) {
        each.remove();
        return true;
      }
    }
    return false;
  }

  public boolean removeFirstOccurrence(Object value) {
    return removeNext(iterator(), value);
  }

  public boolean removeLastOccurrence(Object value) {
    return removeNext(descendingIterator(), value);
  }
}
