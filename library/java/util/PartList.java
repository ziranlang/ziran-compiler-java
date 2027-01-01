package java.util;

/** A part of a list that has no faster one of its own. */
class PartList<E> extends AbstractList<E> {
  final List<E> whole;
  final int from;
  int count;

  PartList(List<E> whole, int from, int to) {
    if (from < 0) throw new IndexOutOfBoundsException("fromIndex = " + from);
    if (to > whole.size()) throw new IndexOutOfBoundsException("toIndex = " + to);
    if (from > to) {
      throw new IllegalArgumentException("fromIndex(" + from + ") > toIndex(" + to + ")");
    }
    this.whole = whole;
    this.from = from;
    count = to - from;
  }

  public int size() {
    return count;
  }

  public E get(int index) {
    check(index);
    return whole.get(from + index);
  }

  public E set(int index, E value) {
    check(index);
    return whole.set(from + index, value);
  }

  public void add(int index, E value) {
    if (index != count) check(index);
    whole.add(from + index, value);
    count++;
  }

  public E remove(int index) {
    check(index);
    count--;
    return whole.remove(from + index);
  }
}
