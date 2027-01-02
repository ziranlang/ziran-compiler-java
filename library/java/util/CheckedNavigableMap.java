package java.util;

class CheckedNavigableMap<K, V> extends CheckedSortedMap<K, V> implements NavigableMap<K, V> {
  final NavigableMap<K, V> tree;

  CheckedNavigableMap(NavigableMap<K, V> map, Class<K> keyType, Class<V> valueType) {
    super(map, keyType, valueType);
    tree = map;
  }

  public Map.Entry<K, V> floorEntry(K key) {
    return tree.floorEntry(key);
  }

  public K floorKey(K key) {
    return tree.floorKey(key);
  }

  public Map.Entry<K, V> lowerEntry(K key) {
    return tree.lowerEntry(key);
  }

  public K lowerKey(K key) {
    return tree.lowerKey(key);
  }

  public Map.Entry<K, V> ceilingEntry(K key) {
    return tree.ceilingEntry(key);
  }

  public K ceilingKey(K key) {
    return tree.ceilingKey(key);
  }

  public Map.Entry<K, V> higherEntry(K key) {
    return tree.higherEntry(key);
  }

  public K higherKey(K key) {
    return tree.higherKey(key);
  }

  public NavigableMap<K, V> headMap(K to, boolean inclusive) {
    return new CheckedNavigableMap<K, V>(tree.headMap(to, inclusive), keyType, valueType);
  }

  public NavigableMap<K, V> tailMap(K from, boolean inclusive) {
    return new CheckedNavigableMap<K, V>(tree.tailMap(from, inclusive), keyType, valueType);
  }

  public NavigableMap<K, V> subMap(K from, boolean fromInclusive, K to, boolean toInclusive) {
    return new CheckedNavigableMap<K, V>(tree.subMap(from, fromInclusive, to, toInclusive), keyType, valueType);
  }

  public NavigableMap<K, V> descendingMap() {
    return new CheckedNavigableMap<K, V>(tree.descendingMap(), keyType, valueType);
  }

  public NavigableSet<K> navigableKeySet() {
    return tree.navigableKeySet();
  }

  public NavigableSet<K> descendingKeySet() {
    return tree.descendingKeySet();
  }

  public NavigableMap<K, V> reversed() {
    return descendingMap();
  }
}
