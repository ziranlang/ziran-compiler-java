package java.util;

import java.lang.ref.WeakReference;

class WeakEntry<K, V> implements Map.Entry<K, V> {
  final int hash;
  private final WeakReference<K> key;
  V value;
  WeakEntry<K, V> next;

  WeakEntry(int hash, K key, V value, WeakEntry<K, V> next) {
    this.hash = hash;
    this.key = key == null ? null : new WeakReference<K>(key);
    this.value = value;
    this.next = next;
  }

  boolean gone() {
    return key != null && key.get() == null;
  }

  public K getKey() {
    return key == null ? null : key.get();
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
    K own = getKey();
    return (own == null ? entry.getKey() == null : own.equals(entry.getKey()))
        && (value == null ? entry.getValue() == null : value.equals(entry.getValue()));
  }

  public int hashCode() {
    K own = getKey();
    return (own == null ? 0 : own.hashCode()) ^ (value == null ? 0 : value.hashCode());
  }

  public String toString() {
    return getKey() + "=" + value;
  }
}
