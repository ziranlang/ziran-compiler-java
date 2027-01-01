package java.util;

import java.util.ConcurrentModificationException;
import java.util.NoSuchElementException;

class LinkCursor<E> implements ListIterator<E> {
  final LinkedList<E> list;
  Link<E> next;
  Link<E> last;
  int index;
  int changes;

  LinkCursor(LinkedList<E> list, int index) {
    this.list = list;
    this.index = index;
    next = list.place(index);
    changes = list.changes;
  }

  private void check() {
    if (changes != list.changes) throw new ConcurrentModificationException();
  }

  public boolean hasNext() {
    return index < list.count;
  }

  public boolean hasPrevious() {
    return index > 0;
  }

  public E next() {
    check();
    if (!hasNext()) throw new NoSuchElementException();
    last = next;
    next = next.after;
    index++;
    return last.value;
  }

  public E previous() {
    check();
    if (!hasPrevious()) throw new NoSuchElementException();
    next = next.before;
    last = next;
    index--;
    return last.value;
  }

  public int nextIndex() {
    return index;
  }

  public int previousIndex() {
    return index - 1;
  }

  public void remove() {
    check();
    if (last == null) throw new IllegalStateException();
    if (next == last) next = last.after;
    else index--;
    list.unlink(last);
    last = null;
    changes = list.changes;
  }

  public void set(E value) {
    if (last == null) throw new IllegalStateException();
    check();
    last.value = value;
  }

  public void add(E value) {
    check();
    last = null;
    list.insert(next, value);
    index++;
    changes = list.changes;
  }
}
