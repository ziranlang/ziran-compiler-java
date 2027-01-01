package java.util;

import java.util.NoSuchElementException;

/** A queue for programs to extend: offer, peek, poll, iterator and size are enough. */
public abstract class AbstractQueue<E> extends AbstractCollection<E> implements Queue<E> {
  public boolean add(E value) {
    if (offer(value)) return true;
    throw new IllegalStateException("Queue full");
  }

  public E remove() {
    E value = poll();
    if (value == null) throw new NoSuchElementException();
    return value;
  }

  public E element() {
    E value = peek();
    if (value == null) throw new NoSuchElementException();
    return value;
  }

  public void clear() {
    while (poll() != null) ;
  }
}
