package java.util;

import java.util.Comparator;
import java.util.NoSuchElementException;

/** A heap in an array. It sifts like the JDK, so equal elements leave in the same order. */
public class PriorityQueue<E> extends AbstractCollection<E> implements Queue<E> {
  Object[] items = new Object[11];
  int count;
  final Comparator<Object> order;

  public PriorityQueue() {
    order = null;
  }

  public PriorityQueue(int capacity) {
    order = null;
  }

  public PriorityQueue(Comparator<E> order) {
    this.order = (Comparator<Object>) order;
  }

  public PriorityQueue(int capacity, Comparator<E> order) {
    this.order = (Comparator<Object>) order;
  }

  public PriorityQueue(Collection<E> other) {
    order = null;
    items = other.toArray();
    count = items.length;
    for (int i = (count >>> 1) - 1; i >= 0; i--) {
      down(i, items[i]);
    }
  }

  private void up(int at, Object value) {
    while (at > 0) {
      int parent = (at - 1) >>> 1;
      if (Sorting.compare(value, items[parent], order) >= 0) break;
      items[at] = items[parent];
      at = parent;
    }
    items[at] = value;
  }

  private void down(int at, Object value) {
    int half = count >>> 1;
    while (at < half) {
      int child = 2 * at + 1;
      if (child + 1 < count && Sorting.compare(items[child], items[child + 1], order) > 0) child++;
      if (Sorting.compare(value, items[child], order) <= 0) break;
      items[at] = items[child];
      at = child;
    }
    items[at] = value;
  }

  void removeAt(int index) {
    count--;
    Object moved = items[count];
    items[count] = null;
    if (index == count) return;
    down(index, moved);
    if (items[index] == moved) up(index, moved);
  }

  public int size() {
    return count;
  }

  public boolean add(E value) {
    return offer(value);
  }

  public boolean offer(E value) {
    if (value == null) throw new NullPointerException();
    if (count == items.length) {
      Object[] next = new Object[count * 2 + 2];
      System.arraycopy(items, 0, next, 0, count);
      items = next;
    }
    count++;
    up(count - 1, value);
    return true;
  }

  public E peek() {
    return count == 0 ? null : (E) items[0];
  }

  public E element() {
    if (count == 0) throw new NoSuchElementException();
    return peek();
  }

  public E poll() {
    if (count == 0) return null;
    E value = (E) items[0];
    count--;
    Object moved = items[count];
    items[count] = null;
    if (count > 0) down(0, moved);
    return value;
  }

  public E remove() {
    if (count == 0) throw new NoSuchElementException();
    return poll();
  }

  public boolean remove(Object value) {
    for (int i = 0; i < count; i++) {
      if (value != null && value.equals(items[i])) {
        removeAt(i);
        return true;
      }
    }
    return false;
  }

  public void clear() {
    items = new Object[11];
    count = 0;
  }

  public Iterator<E> iterator() {
    return new HeapCursor<E>(this);
  }

  public Comparator<E> comparator() {
    return (Comparator<E>) order;
  }
}
