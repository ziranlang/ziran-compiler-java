package java.util;

import java.util.Comparator;

/** A sorted set that nobody can change through it. */
class FixedSortedSet<E> extends FixedSet<E> implements SortedSet<E> {
  final SortedSet<E> sorted;

  FixedSortedSet(SortedSet<E> set) {
    super(set);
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

  public E removeFirst() {
    throw new UnsupportedOperationException();
  }

  public E removeLast() {
    throw new UnsupportedOperationException();
  }

  public SortedSet<E> headSet(E to) {
    return new FixedSortedSet<E>(sorted.headSet(to));
  }

  public SortedSet<E> tailSet(E from) {
    return new FixedSortedSet<E>(sorted.tailSet(from));
  }

  public SortedSet<E> subSet(E from, E to) {
    return new FixedSortedSet<E>(sorted.subSet(from, to));
  }

  public SortedSet<E> reversed() {
    return new FixedSortedSet<E>(sorted.reversed());
  }
}
