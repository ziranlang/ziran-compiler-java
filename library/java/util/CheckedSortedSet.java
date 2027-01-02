package java.util;

import java.util.Comparator;

class CheckedSortedSet<E> extends CheckedSet<E> implements SortedSet<E> {
  final SortedSet<E> sorted;

  CheckedSortedSet(SortedSet<E> set, Class<E> type) {
    super(set, type);
    sorted = set;
  }

  public Comparator<E> comparator() {
    return sorted.comparator();
  }

  public E first() {
    return sorted.first();
  }

  public E last() {
    return sorted.last();
  }

  public E getFirst() {
    return sorted.first();
  }

  public E getLast() {
    return sorted.last();
  }

  public SortedSet<E> headSet(E to) {
    return new CheckedSortedSet<E>(sorted.headSet(to), type);
  }

  public SortedSet<E> tailSet(E from) {
    return new CheckedSortedSet<E>(sorted.tailSet(from), type);
  }

  public SortedSet<E> subSet(E from, E to) {
    return new CheckedSortedSet<E>(sorted.subSet(from, to), type);
  }

  public SortedSet<E> reversed() {
    return sorted.reversed();
  }
}
