package java.util;

import java.util.Comparator;

/** The keys of a TreeMap or of a part of it. */
class TreeKeys<E> extends MapKeys<E> implements NavigableSet<E> {
  final NavigableMap<E, Object> tree;

  TreeKeys(NavigableMap<E, Object> tree) {
    super(tree);
    this.tree = tree;
  }

  /** The same kind of set for a part of the map. */
  NavigableSet<E> keys(NavigableMap<E, Object> part) {
    return new TreeKeys<E>(part);
  }

  public Comparator<E> comparator() {
    return tree.comparator();
  }

  public E first() {
    return tree.firstKey();
  }

  public E last() {
    return tree.lastKey();
  }

  public E getFirst() {
    return tree.firstKey();
  }

  public E getLast() {
    return tree.lastKey();
  }

  public E floor(E value) {
    return tree.floorKey(value);
  }

  public E lower(E value) {
    return tree.lowerKey(value);
  }

  public E ceiling(E value) {
    return tree.ceilingKey(value);
  }

  public E higher(E value) {
    return tree.higherKey(value);
  }

  public E pollFirst() {
    Map.Entry<E, Object> entry = tree.pollFirstEntry();
    return entry == null ? null : entry.getKey();
  }

  public E pollLast() {
    Map.Entry<E, Object> entry = tree.pollLastEntry();
    return entry == null ? null : entry.getKey();
  }

  public NavigableSet<E> headSet(E to) {
    return keys(tree.headMap(to, false));
  }

  public NavigableSet<E> headSet(E to, boolean inclusive) {
    return keys(tree.headMap(to, inclusive));
  }

  public NavigableSet<E> tailSet(E from) {
    return keys(tree.tailMap(from, true));
  }

  public NavigableSet<E> tailSet(E from, boolean inclusive) {
    return keys(tree.tailMap(from, inclusive));
  }

  public NavigableSet<E> subSet(E from, E to) {
    return keys(tree.subMap(from, true, to, false));
  }

  public NavigableSet<E> subSet(E from, boolean fromInclusive, E to, boolean toInclusive) {
    return keys(tree.subMap(from, fromInclusive, to, toInclusive));
  }

  public NavigableSet<E> descendingSet() {
    return keys(tree.descendingMap());
  }

  public NavigableSet<E> reversed() {
    return descendingSet();
  }

  public Iterator<E> descendingIterator() {
    return descendingSet().iterator();
  }
}
