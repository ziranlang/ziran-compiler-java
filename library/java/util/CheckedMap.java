package java.util;

import java.util.Objects;
import java.util.function.BiFunction;

/** A map that refuses a key or a value of another class than theirs at once. */
class CheckedMap<K, V> extends EntryMap<K, V> {
  final Map<K, V> map;
  final Class<K> keyType;
  final Class<V> valueType;

  CheckedMap(Map<K, V> map, Class<K> keyType, Class<V> valueType) {
    this.map = Objects.requireNonNull(map);
    this.keyType = Objects.requireNonNull(keyType);
    this.valueType = Objects.requireNonNull(valueType);
  }

  void check(K key, V value) {
    if (key != null && !keyType.isInstance(key)) {
      throw new ClassCastException("Attempt to insert " + key.getClass() + " key into map with key type " + keyType);
    }
    checked(value);
  }

  V checked(V value) {
    if (value != null && !valueType.isInstance(value)) {
      throw new ClassCastException(
          "Attempt to insert " + value.getClass() + " value into map with value type " + valueType);
    }
    return value;
  }

  MapEntry<K, V> find(Object key) {
    return map.containsKey(key) ? new CheckedEntry<K, V>(this, (K) key, map.get(key)) : null;
  }

  Iterator<Map.Entry<K, V>> entries() {
    return new CheckedEntries<K, V>(this);
  }

  public int size() {
    return map.size();
  }

  public V put(K key, V value) {
    check(key, value);
    return map.put(key, value);
  }

  public V putIfAbsent(K key, V value) {
    check(key, value);
    return map.putIfAbsent(key, value);
  }

  public V replace(K key, V value) {
    check(key, value);
    return map.replace(key, value);
  }

  public void replaceAll(BiFunction<K, V, V> change) {
    map.replaceAll((key, value) -> checked(change.apply(key, value)));
  }

  public V remove(Object key) {
    return map.remove(key);
  }

  public void clear() {
    map.clear();
  }
}
