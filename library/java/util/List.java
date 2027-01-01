package java.util;

import java.util.Comparator;
import java.util.NoSuchElementException;
import java.util.function.UnaryOperator;

public interface List<E> extends SequencedCollection<E> {
  E get(int index);

  E set(int index, E value);

  void add(int index, E value);

  E remove(int index);

  int indexOf(Object value);

  int lastIndexOf(Object value);

  boolean addAll(int index, Collection<E> other);

  default void sort(Comparator<E> order) {
    Object[] values = toArray();
    Sorting.sort(values, 0, values.length, (Comparator<Object>) order);
    for (int i = 0; i < values.length; i++) {
      set(i, (E) values[i]);
    }
  }

  default void replaceAll(UnaryOperator<E> change) {
    for (int i = 0; i < size(); i++) {
      set(i, change.apply(get(i)));
    }
  }

  List<E> subList(int from, int to);

  ListIterator<E> listIterator();

  ListIterator<E> listIterator(int index);

  default void addFirst(E value) {
    add(0, value);
  }

  default void addLast(E value) {
    add(value);
  }

  default E getFirst() {
    if (isEmpty()) throw new NoSuchElementException();
    return get(0);
  }

  default E getLast() {
    if (isEmpty()) throw new NoSuchElementException();
    return get(size() - 1);
  }

  default E removeFirst() {
    if (isEmpty()) throw new NoSuchElementException();
    return remove(0);
  }

  default E removeLast() {
    if (isEmpty()) throw new NoSuchElementException();
    return remove(size() - 1);
  }

  default List<E> reversed() {
    return new ReversedList<E>(this);
  }

  static <T> List<T> of(T... values) {
    ArrayList<T> out = new ArrayList<T>(values.length);
    for (int i = 0; i < values.length; i++) {
      if (values[i] == null) throw new NullPointerException();
      out.add(values[i]);
    }
    out.fixed = 2;
    return out;
  }

  static <T> List<T> copyOf(Collection<T> other) {
    ArrayList<T> out = new ArrayList<T>(other);
    out.fixed = 2;
    return out;
  }
}
