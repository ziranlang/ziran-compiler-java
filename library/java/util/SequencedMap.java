package java.util;

public interface SequencedMap<K, V> extends Map<K, V> {
  SequencedMap<K, V> reversed();

  Map.Entry<K, V> firstEntry();

  Map.Entry<K, V> lastEntry();

  Map.Entry<K, V> pollFirstEntry();

  Map.Entry<K, V> pollLastEntry();

  default V putFirst(K key, V value) {
    throw new UnsupportedOperationException();
  }

  default V putLast(K key, V value) {
    throw new UnsupportedOperationException();
  }

  default SequencedSet<K> sequencedKeySet() {
    return new ChainKeys<K>((SequencedMap<K, Object>) this);
  }

  default SequencedCollection<V> sequencedValues() {
    return new ChainValues<V>((SequencedMap<Object, V>) this);
  }

  default SequencedSet<Map.Entry<K, V>> sequencedEntrySet() {
    return new ChainEntries<K, V>(this);
  }
}
