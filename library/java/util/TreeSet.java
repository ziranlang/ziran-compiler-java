package java.util;

import java.util.Comparator;

public class TreeSet<E> extends TreeKeys<E> {
  public TreeSet() {
    super(new TreeMap<E, Object>());
  }

  public TreeSet(Comparator<E> order) {
    super(new TreeMap<E, Object>(order));
  }

  public TreeSet(Collection<E> other) {
    super(new TreeMap<E, Object>());
    addAll(other);
  }

  public TreeSet(SortedSet<E> other) {
    super(new TreeMap<E, Object>(other.comparator()));
    addAll(other);
  }

  /** A part of another set. */
  private TreeSet(NavigableMap<E, Object> part, boolean shared) {
    super(part);
  }

  NavigableSet<E> keys(NavigableMap<E, Object> part) {
    return new TreeSet<E>(part, true);
  }

  public boolean add(E value) {
    return tree.put(value, Boolean.TRUE) == null;
  }

  public boolean remove(Object value) {
    return tree.remove(value) != null;
  }

  public Object clone() {
    return new TreeSet<E>((SortedSet<E>) this);
  }
}
