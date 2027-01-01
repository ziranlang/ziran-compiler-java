package java.util;

import java.util.Comparator;
import java.util.function.UnaryOperator;

/** A part of a list, which it changes together with its own elements. */
class SubList<E> extends ArrayList<E> {
  final ArrayList<E> whole;
  final int from;

  SubList(ArrayList<E> whole, int from, int to) {
    super(0);
    this.whole = whole;
    this.from = from;
    items = new Object[to - from];
    System.arraycopy(whole.items, from, items, 0, to - from);
    count = to - from;
    fixed = whole.fixed;
  }

  public E set(int index, E value) {
    E old = super.set(index, value);
    whole.set(from + index, value);
    return old;
  }

  public boolean add(E value) {
    add(count, value);
    return true;
  }

  public void add(int index, E value) {
    super.add(index, value);
    whole.add(from + index, value);
  }

  public boolean addAll(int index, Collection<E> other) {
    super.addAll(index, other);
    return whole.addAll(from + index, other);
  }

  public E remove(int index) {
    E old = super.remove(index);
    whole.remove(from + index);
    return old;
  }

  void removeRange(int start, int end) {
    super.removeRange(start, end);
    whole.removeRange(from + start, from + end);
  }

  public void sort(Comparator<E> order) {
    super.sort(order);
    for (int i = 0; i < count; i++) {
      whole.set(from + i, (E) items[i]);
    }
  }

  public void replaceAll(UnaryOperator<E> change) {
    super.replaceAll(change);
    for (int i = 0; i < count; i++) {
      whole.set(from + i, (E) items[i]);
    }
  }
}
