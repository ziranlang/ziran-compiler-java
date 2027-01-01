package java.util;

import java.util.NoSuchElementException;

class HeapCursor<E> implements Iterator<E> {
  final PriorityQueue<E> queue;
  int next;
  boolean read;

  HeapCursor(PriorityQueue<E> queue) {
    this.queue = queue;
  }

  public boolean hasNext() {
    return next < queue.count;
  }

  public E next() {
    if (!hasNext()) throw new NoSuchElementException();
    read = true;
    return (E) queue.items[next++];
  }

  public void remove() {
    if (!read) throw new IllegalStateException();
    read = false;
    next--;
    queue.removeAt(next);
  }
}
