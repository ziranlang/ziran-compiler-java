package java.util;

/** A list from its last element to its first. */
class ReversedList<E> extends AbstractList<E> {
  final List<E> list;

  ReversedList(List<E> list) {
    this.list = list;
  }

  public int size() {
    return list.size();
  }

  public E get(int index) {
    check(index);
    return list.get(list.size() - 1 - index);
  }

  public E set(int index, E value) {
    check(index);
    return list.set(list.size() - 1 - index, value);
  }

  public void add(int index, E value) {
    if (index != list.size()) check(index);
    list.add(list.size() - index, value);
  }

  public E remove(int index) {
    check(index);
    return list.remove(list.size() - 1 - index);
  }

  public List<E> reversed() {
    return list;
  }
}
