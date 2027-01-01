package java.util;

public interface NavigableSet<E> extends SortedSet<E> {
  E floor(E value);

  E lower(E value);

  E ceiling(E value);

  E higher(E value);

  E pollFirst();

  E pollLast();

  NavigableSet<E> headSet(E to, boolean inclusive);

  NavigableSet<E> tailSet(E from, boolean inclusive);

  NavigableSet<E> subSet(E from, boolean fromInclusive, E to, boolean toInclusive);

  NavigableSet<E> descendingSet();

  Iterator<E> descendingIterator();

  NavigableSet<E> reversed();
}
