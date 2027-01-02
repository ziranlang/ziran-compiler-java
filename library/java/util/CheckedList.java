package java.util;

import java.util.Arrays;
import java.util.function.UnaryOperator;

class CheckedList<E> extends CheckedCollection<E> implements List<E> {
  final List<E> list;

  CheckedList(List<E> list, Class<E> type) {
    super(list, type);
    this.list = list;
  }

  public E get(int index) {
    return list.get(index);
  }

  public E set(int index, E value) {
    return list.set(index, checked(value));
  }

  public void add(int index, E value) {
    list.add(index, checked(value));
  }

  public E remove(int index) {
    return list.remove(index);
  }

  public int indexOf(Object value) {
    return list.indexOf(value);
  }

  public int lastIndexOf(Object value) {
    return list.lastIndexOf(value);
  }

  public boolean addAll(int index, Collection<E> other) {
    Object[] given = other.toArray();
    for (Object value : given) checked((E) value);
    return list.addAll(index, Arrays.asList((E[]) given));
  }

  public void replaceAll(UnaryOperator<E> change) {
    list.replaceAll(value -> checked(change.apply(value)));
  }

  public List<E> subList(int from, int to) {
    return new CheckedList<E>(list.subList(from, to), type);
  }

  public ListIterator<E> listIterator() {
    return listIterator(0);
  }

  public ListIterator<E> listIterator(int index) {
    return new CheckedCursor<E>(list.listIterator(index), this);
  }

  public boolean equals(Object other) {
    return other == this || list.equals(other);
  }

  public int hashCode() {
    return list.hashCode();
  }
}
