package java.util;

/** A sorted map with its neighbour searches that nobody can change through it. */
class FixedNavigableMap<K, V> extends FixedSortedMap<K, V> implements NavigableMap<K, V> {
  final NavigableMap<K, V> tree;

  FixedNavigableMap(NavigableMap<K, V> map) {
    super(map);
    tree = map;
  }

  public Map.Entry<K, V> floorEntry(K key) {
    return still(tree.floorEntry(key));
  }

  public K floorKey(K key) {
    return tree.floorKey(key);
  }

  public Map.Entry<K, V> lowerEntry(K key) {
    return still(tree.lowerEntry(key));
  }

  public K lowerKey(K key) {
    return tree.lowerKey(key);
  }

  public Map.Entry<K, V> ceilingEntry(K key) {
    return still(tree.ceilingEntry(key));
  }

  public K ceilingKey(K key) {
    return tree.ceilingKey(key);
  }

  public Map.Entry<K, V> higherEntry(K key) {
    return still(tree.higherEntry(key));
  }

  public K higherKey(K key) {
    return tree.higherKey(key);
  }

  public NavigableMap<K, V> headMap(K to, boolean inclusive) {
    return new FixedNavigableMap<K, V>(tree.headMap(to, inclusive));
  }

  public NavigableMap<K, V> tailMap(K from, boolean inclusive) {
    return new FixedNavigableMap<K, V>(tree.tailMap(from, inclusive));
  }

  public NavigableMap<K, V> subMap(K from, boolean fromInclusive, K to, boolean toInclusive) {
    return new FixedNavigableMap<K, V>(tree.subMap(from, fromInclusive, to, toInclusive));
  }

  public NavigableMap<K, V> descendingMap() {
    return new FixedNavigableMap<K, V>(tree.descendingMap());
  }

  public NavigableSet<K> navigableKeySet() {
    return new FixedNavigableSet<K>(tree.navigableKeySet());
  }

  public NavigableSet<K> descendingKeySet() {
    return new FixedNavigableSet<K>(tree.descendingKeySet());
  }

  public NavigableMap<K, V> reversed() {
    return descendingMap();
  }
}
