package java.util;

import java.util.ConcurrentModificationException;
import java.util.NoSuchElementException;

class ListCursor<E> implements ListIterator<E> {
  final ArrayList<E> list;
  int at;
  int last = -1;
  int changes;

  ListCursor(ArrayList<E> list, int at) {
    this.list = list;
    this.at = at;
    changes = list.modCount;
  }

  void check() {
    if (changes != list.modCount) throw new ConcurrentModificationException();
  }

  public boolean hasNext() {
    return at != list.size();
  }

  public E next() {
    check();
    if (at >= list.size()) throw new NoSuchElementException();
    last = at++;
    return list.get(last);
  }

  public boolean hasPrevious() {
    return at != 0;
  }

  public E previous() {
    check();
    if (at == 0) throw new NoSuchElementException();
    last = --at;
    return list.get(last);
  }

  public int nextIndex() {
    return at;
  }

  public int previousIndex() {
    return at - 1;
  }

  public void remove() {
    if (last < 0) throw new IllegalStateException();
    check();
    list.remove(last);
    at = last;
    last = -1;
    changes = list.modCount;
  }

  public void set(E value) {
    if (last < 0) throw new IllegalStateException();
    check();
    list.set(last, value);
  }

  public void add(E value) {
    check();
    list.add(at++, value);
    last = -1;
    changes = list.modCount;
  }
}
