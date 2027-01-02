package java.util;

import java.util.Comparator;
import java.util.function.UnaryOperator;

/** A list that nobody can change through it. */
class FixedList<E> extends FixedCollection<E> implements List<E>, RandomAccess {
  final List<E> list;

  FixedList(List<E> list) {
    super(list);
    this.list = list;
  }

  public E get(int index) {
    return list.get(index);
  }

  public int indexOf(Object value) {
    return list.indexOf(value);
  }

  public int lastIndexOf(Object value) {
    return list.lastIndexOf(value);
  }

  public E set(int index, E value) {
    throw new UnsupportedOperationException();
  }

  public void add(int index, E value) {
    throw new UnsupportedOperationException();
  }

  public E remove(int index) {
    throw new UnsupportedOperationException();
  }

  public boolean addAll(int index, Collection<E> other) {
    throw new UnsupportedOperationException();
  }

  public void sort(Comparator<E> order) {
    throw new UnsupportedOperationException();
  }

  public void replaceAll(UnaryOperator<E> change) {
    throw new UnsupportedOperationException();
  }

  public List<E> subList(int from, int to) {
    return new FixedList<E>(list.subList(from, to));
  }

  public ListIterator<E> listIterator() {
    return listIterator(0);
  }

  public ListIterator<E> listIterator(int index) {
    ArrayList<E> copy = new ArrayList<E>(list);
    copy.fixed = 2;
    return copy.listIterator(index);
  }

  public boolean equals(Object other) {
    return list.equals(other);
  }

  public int hashCode() {
    return list.hashCode();
  }
}
