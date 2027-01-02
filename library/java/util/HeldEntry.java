package java.util;

/** An entry that a map gives when asked for a key. A new value goes to the map. */
class HeldEntry<K, V> extends MapEntry<K, V> {
  private final Map<K, V> map;

  HeldEntry(Map<K, V> map, K key, V value) {
    super(key, value);
    this.map = map;
  }

  public V setValue(V next) {
    map.put(key, next);
    return super.setValue(next);
  }
}
