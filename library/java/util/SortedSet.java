package java.util;

import java.util.Comparator;

public interface SortedSet<E> extends SequencedSet<E> {
  Comparator<E> comparator();

  E first();

  E last();

  SortedSet<E> headSet(E to);

  SortedSet<E> tailSet(E from);

  SortedSet<E> subSet(E from, E to);

  SortedSet<E> reversed();
}
