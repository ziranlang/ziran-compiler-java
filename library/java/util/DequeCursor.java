package java.util;

import java.util.ConcurrentModificationException;
import java.util.NoSuchElementException;

class DequeCursor<E> implements Iterator<E> {
  final ArrayDeque<E> deque;
  final int step;
  int next;
  int last = -1;

  DequeCursor(ArrayDeque<E> deque, int step) {
    this.deque = deque;
    this.step = step;
    next = step > 0 ? 0 : deque.count - 1;
  }

  public boolean hasNext() {
    return next >= 0 && next < deque.count;
  }

  public E next() {
    if (!hasNext()) throw new NoSuchElementException();
    last = next;
    next += step;
    return (E) deque.items[(deque.first + last) & (deque.items.length - 1)];
  }

  public void remove() {
    if (last < 0) throw new IllegalStateException();
    deque.removeAt(last);
    if (step > 0) next--;
    last = -1;
  }
}
