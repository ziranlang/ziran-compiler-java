package java.util;

/** An entry that shows what a map held and cannot change it. */
class FixedEntry<K, V> extends MapEntry<K, V> {
  FixedEntry(K key, V value) {
    super(key, value);
  }

  /** A copy of ENTRY, or nothing for nothing. */
  static <A, B> Map.Entry<A, B> of(MapEntry<A, B> entry) {
    return entry == null ? null : new FixedEntry<A, B>(entry.key, entry.value);
  }

  public V setValue(V next) {
    throw new UnsupportedOperationException();
  }
}
