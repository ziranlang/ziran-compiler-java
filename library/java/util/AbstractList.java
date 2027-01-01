package java.util;

import java.util.Comparator;
import java.util.function.UnaryOperator;

/** What a list needs beyond its size and the element at an index. */
public abstract class AbstractList<E> extends AbstractCollection<E> implements List<E> {
  protected int modCount;

  public abstract E get(int index);

  void check(int index) {
    if (index < 0 || index >= size()) {
      throw new IndexOutOfBoundsException("Index " + index + " out of bounds for length " + size());
    }
  }

  public E set(int index, E value) {
    throw new UnsupportedOperationException();
  }

  public boolean add(E value) {
    add(size(), value);
    return true;
  }

  public void add(int index, E value) {
    throw new UnsupportedOperationException();
  }

  public E remove(int index) {
    throw new UnsupportedOperationException();
  }

  public boolean addAll(int index, Collection<E> other) {
    Object[] values = other.toArray();
    for (int i = 0; i < values.length; i++) {
      add(index + i, (E) values[i]);
    }
    return values.length != 0;
  }

  public int indexOf(Object value) {
    for (int i = 0; i < size(); i++) {
      E own = get(i);
      if (value == null ? own == null : value.equals(own)) return i;
    }
    return -1;
  }

  public int lastIndexOf(Object value) {
    for (int i = size() - 1; i >= 0; i--) {
      E own = get(i);
      if (value == null ? own == null : value.equals(own)) return i;
    }
    return -1;
  }

  public void clear() {
    for (int i = size() - 1; i >= 0; i--) {
      remove(i);
    }
  }

  public void sort(Comparator<E> order) {
    Object[] values = toArray();
    Sorting.sort(values, 0, values.length, (Comparator<Object>) order);
    for (int i = 0; i < values.length; i++) {
      set(i, (E) values[i]);
    }
  }

  public void replaceAll(UnaryOperator<E> change) {
    for (int i = 0; i < size(); i++) {
      set(i, change.apply(get(i)));
    }
  }

  public List<E> subList(int from, int to) {
    return new PartList<E>(this, from, to);
  }

  public Iterator<E> iterator() {
    return new IndexCursor<E>(this, 0);
  }

  public ListIterator<E> listIterator() {
    return new IndexCursor<E>(this, 0);
  }

  public ListIterator<E> listIterator(int index) {
    if (index < 0 || index > size()) throw new IndexOutOfBoundsException("Index: " + index);
    return new IndexCursor<E>(this, index);
  }

  public boolean equals(Object other) {
    return other == this || (other instanceof List && Sorting.same(this, (List<E>) other));
  }

  public int hashCode() {
    return Sorting.hash(this);
  }
}
