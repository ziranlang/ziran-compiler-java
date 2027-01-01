package java.util;

class HashEntry<K, V> extends MapEntry<K, V> {
  final int hash;
  /** The next entry of the same place in the table. */
  HashEntry<K, V> next;
  /** The neighbours in a map that keeps an order of its own. */
  HashEntry<K, V> before;
  HashEntry<K, V> after;

  HashEntry(int hash, K key, V value) {
    super(key, value);
    this.hash = hash;
  }
}
