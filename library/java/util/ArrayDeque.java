package java.util;

/** A ring of values. Its length is a power of two. */
public class ArrayDeque<E> extends AbstractDeque<E> {
  Object[] items;
  int first;
  int count;

  public ArrayDeque() {
    items = new Object[16];
  }

  public ArrayDeque(int capacity) {
    items = new Object[HashMap.power(capacity)];
  }

  public ArrayDeque(Collection<E> other) {
    items = new Object[HashMap.power(other.size())];
    addAll(other);
  }

  public int size() {
    return count;
  }

  private void grow() {
    if (count < items.length) return;
    Object[] next = new Object[items.length * 2];
    for (int i = 0; i < count; i++) {
      next[i] = items[(first + i) & (items.length - 1)];
    }
    items = next;
    first = 0;
  }

  public void addFirst(E value) {
    if (value == null) throw new NullPointerException();
    grow();
    first = (first - 1) & (items.length - 1);
    items[first] = value;
    count++;
  }

  public void addLast(E value) {
    if (value == null) throw new NullPointerException();
    grow();
    items[(first + count) & (items.length - 1)] = value;
    count++;
  }

  public E peekFirst() {
    return count == 0 ? null : (E) items[first];
  }

  public E peekLast() {
    return count == 0 ? null : (E) items[(first + count - 1) & (items.length - 1)];
  }

  public E pollFirst() {
    if (count == 0) return null;
    E value = (E) items[first];
    items[first] = null;
    first = (first + 1) & (items.length - 1);
    count--;
    return value;
  }

  public E pollLast() {
    if (count == 0) return null;
    int last = (first + count - 1) & (items.length - 1);
    E value = (E) items[last];
    items[last] = null;
    count--;
    return value;
  }

  void removeAt(int index) {
    int mask = items.length - 1;
    for (int i = index; i < count - 1; i++) {
      items[(first + i) & mask] = items[(first + i + 1) & mask];
    }
    pollLast();
  }

  public void clear() {
    items = new Object[16];
    first = 0;
    count = 0;
  }

  public Iterator<E> iterator() {
    return new DequeCursor<E>(this, 1);
  }

  public Iterator<E> descendingIterator() {
    return new DequeCursor<E>(this, -1);
  }

  public Object clone() {
    return new ArrayDeque<E>((Collection<E>) this);
  }
}
