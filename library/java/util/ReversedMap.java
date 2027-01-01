package java.util;

/** A LinkedHashMap from its last entry to its first. */
class ReversedMap<K, V> extends AbstractMap<K, V> implements SequencedMap<K, V> {
  final LinkedHashMap<K, V> map;

  ReversedMap(LinkedHashMap<K, V> map) {
    this.map = map;
  }

  MapEntry<K, V> find(Object key) {
    return map.find(key);
  }

  void used(MapEntry<K, V> entry) {
    map.used(entry);
  }

  Iterator<Map.Entry<K, V>> entries() {
    return new ChainCursor<K, V>(map, true);
  }

  public int size() {
    return map.size();
  }

  public V put(K key, V value) {
    return map.put(key, value);
  }

  public V remove(Object key) {
    return map.remove(key);
  }

  public void clear() {
    map.clear();
  }

  public SequencedMap<K, V> reversed() {
    return map;
  }

  public Map.Entry<K, V> firstEntry() {
    return map.lastEntry();
  }

  public Map.Entry<K, V> lastEntry() {
    return map.firstEntry();
  }

  public Map.Entry<K, V> pollFirstEntry() {
    return map.pollLastEntry();
  }

  public Map.Entry<K, V> pollLastEntry() {
    return map.pollFirstEntry();
  }

  public V putFirst(K key, V value) {
    return map.putLast(key, value);
  }

  public V putLast(K key, V value) {
    return map.putFirst(key, value);
  }
}
