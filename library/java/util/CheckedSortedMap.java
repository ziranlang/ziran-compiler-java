package java.util;

import java.util.Comparator;

class CheckedSortedMap<K, V> extends CheckedMap<K, V> implements SortedMap<K, V> {
  final SortedMap<K, V> sorted;

  CheckedSortedMap(SortedMap<K, V> map, Class<K> keyType, Class<V> valueType) {
    super(map, keyType, valueType);
    sorted = map;
  }

  public Comparator<K> comparator() {
    return sorted.comparator();
  }

  public K firstKey() {
    return sorted.firstKey();
  }

  public K lastKey() {
    return sorted.lastKey();
  }

  public Map.Entry<K, V> firstEntry() {
    return sorted.firstEntry();
  }

  public Map.Entry<K, V> lastEntry() {
    return sorted.lastEntry();
  }

  public Map.Entry<K, V> pollFirstEntry() {
    return sorted.pollFirstEntry();
  }

  public Map.Entry<K, V> pollLastEntry() {
    return sorted.pollLastEntry();
  }

  public SortedMap<K, V> headMap(K to) {
    return new CheckedSortedMap<K, V>(sorted.headMap(to), keyType, valueType);
  }

  public SortedMap<K, V> tailMap(K from) {
    return new CheckedSortedMap<K, V>(sorted.tailMap(from), keyType, valueType);
  }

  public SortedMap<K, V> subMap(K from, K to) {
    return new CheckedSortedMap<K, V>(sorted.subMap(from, to), keyType, valueType);
  }

  public SortedMap<K, V> reversed() {
    return sorted.reversed();
  }
}
