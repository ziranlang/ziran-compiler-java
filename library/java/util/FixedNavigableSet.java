package java.util;

/** A sorted set with its neighbour searches that nobody can change through it. */
class FixedNavigableSet<E> extends FixedSortedSet<E> implements NavigableSet<E> {
  final NavigableSet<E> tree;

  FixedNavigableSet(NavigableSet<E> set) {
    super(set);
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
    throw new UnsupportedOperationException();
  }

  public E pollLast() {
    throw new UnsupportedOperationException();
  }

  public NavigableSet<E> headSet(E to, boolean inclusive) {
    return new FixedNavigableSet<E>(tree.headSet(to, inclusive));
  }

  public NavigableSet<E> tailSet(E from, boolean inclusive) {
    return new FixedNavigableSet<E>(tree.tailSet(from, inclusive));
  }

  public NavigableSet<E> subSet(E from, boolean fromInclusive, E to, boolean toInclusive) {
    return new FixedNavigableSet<E>(tree.subSet(from, fromInclusive, to, toInclusive));
  }

  public NavigableSet<E> descendingSet() {
    return new FixedNavigableSet<E>(tree.descendingSet());
  }

  public Iterator<E> descendingIterator() {
    return descendingSet().iterator();
  }

  public NavigableSet<E> reversed() {
    return descendingSet();
  }
}
