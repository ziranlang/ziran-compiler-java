package java.util;

class MapEntry<K, V> implements Map.Entry<K, V> {
  final K key;
  V value;

  MapEntry(K key, V value) {
    this.key = key;
    this.value = value;
  }

  public K getKey() {
    return key;
  }

  public V getValue() {
    return value;
  }

  public V setValue(V next) {
    V old = value;
    value = next;
    return old;
  }

  public boolean equals(Object other) {
    if (!(other instanceof Map.Entry)) return false;
    Map.Entry<K, V> entry = (Map.Entry<K, V>) other;
    return (key == null ? entry.getKey() == null : key.equals(entry.getKey()))
        && (value == null ? entry.getValue() == null : value.equals(entry.getValue()));
  }

  public int hashCode() {
    return (key == null ? 0 : key.hashCode()) ^ (value == null ? 0 : value.hashCode());
  }

  public String toString() {
    return key + "=" + value;
  }
}
