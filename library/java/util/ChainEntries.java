package java.util;

class ChainEntries<K, V> extends MapEntries<K, V> implements SequencedSet<Map.Entry<K, V>> {
  final SequencedMap<K, V> chain;

  ChainEntries(SequencedMap<K, V> chain) {
    super((AbstractMap<K, V>) chain);
    this.chain = chain;
  }

  public SequencedSet<Map.Entry<K, V>> reversed() {
    return new ChainEntries<K, V>(chain.reversed());
  }
}
