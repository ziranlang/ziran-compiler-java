package java.util;

class ChainValues<V> extends MapValues<V> implements SequencedCollection<V> {
  final SequencedMap<Object, V> chain;

  ChainValues(SequencedMap<Object, V> chain) {
    super(chain);
    this.chain = chain;
  }

  public SequencedCollection<V> reversed() {
    return new ChainValues<V>(chain.reversed());
  }
}
