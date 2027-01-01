package java.util.concurrent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;

/** A list whose iterators keep walking the values that it had at their start. */
public class CopyOnWriteArrayList<E> extends ArrayList<E> {
  public CopyOnWriteArrayList() {
    super();
  }

  public CopyOnWriteArrayList(Collection<E> other) {
    super(other);
  }

  public CopyOnWriteArrayList(E[] values) {
    super();
    for (E value : values) add(value);
  }

  public boolean addIfAbsent(E value) {
    return !contains(value) && add(value);
  }

  public Iterator<E> iterator() {
    Object[] now = toArray();
    return new Iterator<E>() {
      private int at;

      public boolean hasNext() {
        return at < now.length;
      }

      public E next() {
        if (at >= now.length) throw new java.util.NoSuchElementException();
        return (E) now[at++];
      }
    };
  }
}
