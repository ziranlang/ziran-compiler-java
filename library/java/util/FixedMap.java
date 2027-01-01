package java.util;

import java.util.function.BiFunction;

/** A map that nobody can change through it. */
class FixedMap<K, V> extends AbstractMap<K, V> {
  final Map<K, V> map;

  FixedMap(Map<K, V> map) {
    this.map = map;
  }

  MapEntry<K, V> find(Object key) {
    return map.containsKey(key) ? new MapEntry<K, V>((K) key, map.get(key)) : null;
  }

  Iterator<Map.Entry<K, V>> entries() {
    return new FixedCursor<Map.Entry<K, V>>(map.entrySet().iterator());
  }

  public int size() {
    return map.size();
  }

  public V put(K key, V value) {
    throw new UnsupportedOperationException();
  }

  public V putIfAbsent(K key, V value) {
    throw new UnsupportedOperationException();
  }

  public V remove(Object key) {
    throw new UnsupportedOperationException();
  }

  public V replace(K key, V value) {
    throw new UnsupportedOperationException();
  }

  public boolean replace(K key, V old, V value) {
    throw new UnsupportedOperationException();
  }

  public void replaceAll(BiFunction<K, V, V> change) {
    throw new UnsupportedOperationException();
  }

  public void clear() {
    throw new UnsupportedOperationException();
  }
}
