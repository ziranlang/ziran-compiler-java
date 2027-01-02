package java.util;

import java.util.Comparator;
import java.util.concurrent.ConcurrentNavigableMap;

/** The tree of a ConcurrentSkipListMap: no null, and a walk that goes on while it changes. */
public class ConcurrentTree<K, V> extends TreeMap<K, V> implements ConcurrentNavigableMap<K, V> {
  public ConcurrentTree(Comparator<K> order) {
    super(order);
    shared = true;
  }

  TreeView<K, V> view(boolean down, int lowBound, Object low, int highBound, Object high) {
    return new ConcurrentTreeView<K, V>(this, down, lowBound, low, highBound, high);
  }

  MapEntry<K, V> find(Object key) {
    if (key == null) throw new NullPointerException();
    return super.find(key);
  }

  public V put(K key, V value) {
    if (value == null) throw new NullPointerException();
    return super.put(key, value);
  }

  public boolean containsValue(Object value) {
    if (value == null) throw new NullPointerException();
    return super.containsValue(value);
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
