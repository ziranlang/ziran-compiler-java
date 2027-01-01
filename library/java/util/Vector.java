package java.util;

import java.util.NoSuchElementException;

public class Vector<E> extends ArrayList<E> {
  /** How many places a full vector gains. Without a number it doubles. */
  int increment;

  public Vector() {
    super();
  }

  public Vector(int capacity) {
    super(capacity);
  }

  public Vector(int capacity, int increment) {
    super(capacity);
    this.increment = increment;
  }

  public Vector(Collection<E> other) {
    super(other);
  }

  public E elementAt(int index) {
    if (index >= count) throw new ArrayIndexOutOfBoundsException(index + " >= " + count);
    return get(index);
  }

  public E firstElement() {
    if (count == 0) throw new NoSuchElementException();
    return get(0);
  }

  public E lastElement() {
    if (count == 0) throw new NoSuchElementException();
    return get(count - 1);
  }

  public void addElement(E value) {
    add(value);
  }

  public void insertElementAt(E value, int index) {
    add(index, value);
  }

  public void setElementAt(E value, int index) {
    set(index, value);
  }

  public boolean removeElement(Object value) {
    return remove(value);
  }

  public void removeElementAt(int index) {
    remove(index);
  }

  public void removeAllElements() {
    clear();
  }

  public void ensureCapacity(int capacity) {
    if (capacity <= items.length) return;
    int grown = items.length + (increment > 0 ? increment : items.length);
    resize(grown < capacity ? capacity : grown);
  }

  private void resize(int capacity) {
    Object[] next = new Object[capacity];
    System.arraycopy(items, 0, next, 0, count);
    items = next;
  }

  public void trimToSize() {
    if (count < items.length) resize(count);
  }

  public int capacity() {
    return items.length;
  }

  public void setSize(int size) {
    if (size < 0) throw new ArrayIndexOutOfBoundsException(size);
    if (size < count) {
      removeRange(size, count);
    } else {
      ensureCapacity(size);
      count = size;
      modCount++;
    }
  }

  public int indexOf(Object value, int from) {
    for (int i = from; i < count; i++) {
      if (value == null ? items[i] == null : value.equals(items[i])) return i;
    }
    return -1;
  }

  public int lastIndexOf(Object value, int from) {
    if (from >= count) throw new IndexOutOfBoundsException(from + " >= " + count);
    for (int i = from; i >= 0; i--) {
      if (value == null ? items[i] == null : value.equals(items[i])) return i;
    }
    return -1;
  }

  public Enumeration<E> elements() {
    return new CursorEnumeration<E>(iterator());
  }

  public void copyInto(Object[] target) {
    System.arraycopy(items, 0, target, 0, count);
  }

  public Object clone() {
    return new Vector<E>((Collection<E>) this);
  }
}
