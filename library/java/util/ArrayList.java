package java.util;

import java.util.Comparator;
import java.util.function.UnaryOperator;

public class ArrayList<E> extends AbstractList<E> implements RandomAccess {
  Object[] items;
  int count;
  /** 1: the size is fixed, 2: nothing can change. */
  int fixed;

  public ArrayList() {
    items = new Object[10];
  }

  public ArrayList(int capacity) {
    if (capacity < 0) throw new IllegalArgumentException("Illegal Capacity: " + capacity);
    items = new Object[capacity];
  }

  public ArrayList(Collection<E> other) {
    items = other.toArray();
    count = items.length;
  }

  /** What Arrays.asList gives for single values: a list of a fixed size. */
  static <T> List<T> asList(T... values) {
    return asList$array(values);
  }

  /** The same for an array: changes of the list and of the array are seen in both. */
  static <T> List<T> asList$array(T[] values) {
    ArrayList<T> out = new ArrayList<T>(0);
    out.items = values;
    out.count = values.length;
    out.fixed = 1;
    return out;
  }

  void check(int index) {
    if (index < 0 || index >= count) {
      if (fixed == 2 && (count == 1 || count == 2)) {
        throw new IndexOutOfBoundsException("Index: " + index + " Size: " + count);
      }
      String text = "Index " + index + " out of bounds for length " + count;
      if (fixed != 0) throw new ArrayIndexOutOfBoundsException(text);
      throw new IndexOutOfBoundsException(text);
    }
  }

  void resizable() {
    if (fixed != 0) throw new UnsupportedOperationException();
    modCount++;
  }

  public void ensureCapacity(int capacity) {
    if (capacity <= items.length) return;
    int grown = items.length + (items.length >> 1);
    Object[] next = new Object[grown < capacity ? capacity : grown];
    System.arraycopy(items, 0, next, 0, count);
    items = next;
  }

  public void trimToSize() {
  }

  public int size() {
    return count;
  }

  public boolean isEmpty() {
    return count == 0;
  }

  public E get(int index) {
    check(index);
    return (E) items[index];
  }

  public E set(int index, E value) {
    if (fixed == 2) throw new UnsupportedOperationException();
    check(index);
    E old = (E) items[index];
    items[index] = value;
    return old;
  }

  public boolean add(E value) {
    resizable();
    if (count == items.length) ensureCapacity(count + 1);
    items[count++] = value;
    return true;
  }

  public void add(int index, E value) {
    resizable();
    if (index < 0 || index > count) {
      throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + count);
    }
    if (count == items.length) ensureCapacity(count + 1);
    System.arraycopy(items, index, items, index + 1, count - index);
    items[index] = value;
    count++;
  }

  public boolean addAll(Collection<E> other) {
    return addAll(count, other);
  }

  public boolean addAll(int index, Collection<E> other) {
    resizable();
    if (index < 0 || index > count) {
      throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + count);
    }
    Object[] values = other.toArray();
    ensureCapacity(count + values.length);
    System.arraycopy(items, index, items, index + values.length, count - index);
    System.arraycopy(values, 0, items, index, values.length);
    count += values.length;
    return values.length != 0;
  }

  public E remove(int index) {
    if (fixed != 0) throw new UnsupportedOperationException();
    check(index);
    modCount++;
    E old = (E) items[index];
    count--;
    System.arraycopy(items, index + 1, items, index, count - index);
    items[count] = null;
    return old;
  }

  public boolean remove(Object value) {
    int index = indexOf(value);
    if (index >= 0) remove(index);
    else if (fixed == 2) throw new UnsupportedOperationException();
    return index >= 0;
  }

  void removeRange(int from, int to) {
    resizable();
    System.arraycopy(items, to, items, from, count - to);
    int left = count - (to - from);
    while (count > left) {
      items[--count] = null;
    }
  }

  public int indexOf(Object value) {
    for (int i = 0; i < count; i++) {
      if (value == null ? items[i] == null : value.equals(items[i])) return i;
    }
    return -1;
  }

  public int lastIndexOf(Object value) {
    for (int i = count - 1; i >= 0; i--) {
      if (value == null ? items[i] == null : value.equals(items[i])) return i;
    }
    return -1;
  }

  public boolean contains(Object value) {
    return indexOf(value) >= 0;
  }

  public void clear() {
    removeRange(0, count);
  }

  public Object[] toArray() {
    Object[] out = new Object[count];
    System.arraycopy(items, 0, out, 0, count);
    return out;
  }

  public void sort(Comparator<E> order) {
    if (fixed == 2) throw new UnsupportedOperationException();
    Sorting.sort(items, 0, count, (Comparator<Object>) order);
    modCount++;
  }

  public void replaceAll(UnaryOperator<E> change) {
    if (fixed == 2) throw new UnsupportedOperationException();
    for (int i = 0; i < count; i++) {
      items[i] = change.apply((E) items[i]);
    }
  }

  public List<E> subList(int from, int to) {
    if (from < 0) throw new IndexOutOfBoundsException("fromIndex = " + from);
    if (to > count) throw new IndexOutOfBoundsException("toIndex = " + to);
    if (from > to) {
      throw new IllegalArgumentException("fromIndex(" + from + ") > toIndex(" + to + ")");
    }
    return new SubList<E>(this, from, to);
  }

  public Iterator<E> iterator() {
    return new ListCursor<E>(this, 0);
  }

  public ListIterator<E> listIterator() {
    return new ListCursor<E>(this, 0);
  }

  public ListIterator<E> listIterator(int index) {
    if (index < 0 || index > count) throw new IndexOutOfBoundsException("Index: " + index);
    return new ListCursor<E>(this, index);
  }

  public boolean equals(Object other) {
    if (other == this) return true;
    if (!(other instanceof List)) return false;
    List<E> list = (List<E>) other;
    if (list.size() != count) return false;
    for (int i = 0; i < count; i++) {
      Object value = list.get(i);
      if (value == null ? items[i] != null : !value.equals(items[i])) return false;
    }
    return true;
  }

  public int hashCode() {
    int hash = 1;
    for (int i = 0; i < count; i++) {
      hash = 31 * hash + (items[i] == null ? 0 : items[i].hashCode());
    }
    return hash;
  }

  public Object clone() {
    return new ArrayList<E>((Collection<E>) this);
  }
}
