package java.util;

import java.util.NoSuchElementException;

/** A list for programs to extend that only walks: listIterator and size are enough. */
public abstract class AbstractSequentialList<E> extends AbstractList<E> {
  public abstract ListIterator<E> listIterator(int index);

  private ListIterator<E> before(int index) {
    ListIterator<E> each = listIterator(index);
    if (!each.hasNext()) throw new IndexOutOfBoundsException("Index: " + index);
    return each;
  }

  public E get(int index) {
    return before(index).next();
  }

  public E set(int index, E value) {
    ListIterator<E> each = before(index);
    E old = each.next();
    each.set(value);
    return old;
  }

  public void add(int index, E value) {
    listIterator(index).add(value);
  }

  public E remove(int index) {
    ListIterator<E> each = before(index);
    E old = each.next();
    each.remove();
    return old;
  }

  public Iterator<E> iterator() {
    return listIterator(0);
  }

  public ListIterator<E> listIterator() {
    return listIterator(0);
  }
}
