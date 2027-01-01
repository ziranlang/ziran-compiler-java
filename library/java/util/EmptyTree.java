package java.util;

/** A sorted map that stays empty. */
class EmptyTree<K, V> extends TreeMap<K, V> {
  public V put(K key, V value) {
    throw new UnsupportedOperationException();
  }
}
