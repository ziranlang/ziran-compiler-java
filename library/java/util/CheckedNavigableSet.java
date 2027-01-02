package java.util;

class CheckedNavigableSet<E> extends CheckedSortedSet<E> implements NavigableSet<E> {
  final NavigableSet<E> tree;

  CheckedNavigableSet(NavigableSet<E> set, Class<E> type) {
    super(set, type);
    tree = set;
  }

  public E floor(E value) {
    return tree.floor(value);
  }

  public E lower(E value) {
    return tree.lower(value);
  }

  public E ceiling(E value) {
    return tree.ceiling(value);
  }

  public E higher(E value) {
    return tree.higher(value);
  }

  public E pollFirst() {
    return tree.pollFirst();
  }

  public E pollLast() {
    return tree.pollLast();
  }

  public NavigableSet<E> headSet(E to, boolean inclusive) {
    return new CheckedNavigableSet<E>(tree.headSet(to, inclusive), type);
  }

  public NavigableSet<E> tailSet(E from, boolean inclusive) {
    return new CheckedNavigableSet<E>(tree.tailSet(from, inclusive), type);
  }

  public NavigableSet<E> subSet(E from, boolean fromInclusive, E to, boolean toInclusive) {
    return new CheckedNavigableSet<E>(tree.subSet(from, fromInclusive, to, toInclusive), type);
  }

  public NavigableSet<E> descendingSet() {
    return new CheckedNavigableSet<E>(tree.descendingSet(), type);
  }

  public Iterator<E> descendingIterator() {
    return descendingSet().iterator();
  }

  public NavigableSet<E> reversed() {
    return descendingSet();
  }
}
