package java.util;

import java.util.NoSuchElementException;

class IndexCursor<E> implements ListIterator<E> {
  final List<E> list;
  int next;
  int last = -1;

  IndexCursor(List<E> list, int next) {
    this.list = list;
    this.next = next;
  }

  public boolean hasNext() {
    return next < list.size();
  }

  public boolean hasPrevious() {
    return next > 0;
  }

  public E next() {
    if (!hasNext()) throw new NoSuchElementException();
    last = next++;
    return list.get(last);
  }

  public E previous() {
    if (next <= 0) throw new NoSuchElementException();
    last = --next;
    return list.get(last);
  }

  public int nextIndex() {
    return next;
  }

  public int previousIndex() {
    return next - 1;
  }

  public void remove() {
    if (last < 0) throw new IllegalStateException();
    list.remove(last);
    next = last;
    last = -1;
  }

  public void set(E value) {
    if (last < 0) throw new IllegalStateException();
    list.set(last, value);
  }

  public void add(E value) {
    list.add(next++, value);
    last = -1;
  }
}
