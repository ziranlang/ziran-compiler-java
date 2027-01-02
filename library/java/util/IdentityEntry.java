package java.util;

class IdentityEntry<K, V> extends HashEntry<K, V> {
  IdentityEntry(int hash, K key, V value) {
    super(hash, key, value);
  }

  public boolean equals(Object other) {
    if (!(other instanceof Map.Entry)) return false;
    Map.Entry<K, V> entry = (Map.Entry<K, V>) other;
    return entry.getKey() == key && entry.getValue() == value;
  }

  public int hashCode() {
    return System.identityHashCode(key) ^ System.identityHashCode(value);
  }
}
