package java.util;

import java.util.concurrent.ConcurrentNavigableMap;

/** A part of a ConcurrentTree. */
class ConcurrentTreeView<K, V> extends TreeView<K, V> implements ConcurrentNavigableMap<K, V> {
  ConcurrentTreeView(
      TreeMap<K, V> tree, boolean down, int lowBound, Object low, int highBound, Object high) {
    super(tree, down, lowBound, low, highBound, high);
  }

  public ConcurrentNavigableMap<K, V> headMap(K to) {
    return (ConcurrentNavigableMap<K, V>) super.headMap(to);
  }

  public ConcurrentNavigableMap<K, V> headMap(K to, boolean inclusive) {
    return (ConcurrentNavigableMap<K, V>) super.headMap(to, inclusive);
  }

  public ConcurrentNavigableMap<K, V> tailMap(K from) {
    return (ConcurrentNavigableMap<K, V>) super.tailMap(from);
  }

  public ConcurrentNavigableMap<K, V> tailMap(K from, boolean inclusive) {
    return (ConcurrentNavigableMap<K, V>) super.tailMap(from, inclusive);
  }

  public ConcurrentNavigableMap<K, V> subMap(K from, K to) {
    return (ConcurrentNavigableMap<K, V>) super.subMap(from, to);
  }

  public ConcurrentNavigableMap<K, V> subMap(K from, boolean fromInclusive, K to, boolean toInclusive) {
    return (ConcurrentNavigableMap<K, V>) super.subMap(from, fromInclusive, to, toInclusive);
  }

  public ConcurrentNavigableMap<K, V> descendingMap() {
    return (ConcurrentNavigableMap<K, V>) super.descendingMap();
  }

  public NavigableSet<K> keySet() {
    return navigableKeySet();
  }
}
