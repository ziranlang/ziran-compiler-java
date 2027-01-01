package java.util;

public interface NavigableMap<K, V> extends SortedMap<K, V> {
  Map.Entry<K, V> floorEntry(K key);

  Map.Entry<K, V> lowerEntry(K key);

  Map.Entry<K, V> ceilingEntry(K key);

  Map.Entry<K, V> higherEntry(K key);

  K floorKey(K key);

  K lowerKey(K key);

  K ceilingKey(K key);

  K higherKey(K key);

  NavigableMap<K, V> headMap(K to, boolean inclusive);

  NavigableMap<K, V> tailMap(K from, boolean inclusive);

  NavigableMap<K, V> subMap(K from, boolean fromInclusive, K to, boolean toInclusive);

  NavigableMap<K, V> descendingMap();

  NavigableSet<K> navigableKeySet();

  NavigableSet<K> descendingKeySet();

  NavigableMap<K, V> reversed();
}
