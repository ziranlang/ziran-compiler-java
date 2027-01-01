package java.util;

/** The keys of a map that has a first and a last one. */
class ChainKeys<E> extends MapKeys<E> implements SequencedSet<E> {
  final SequencedMap<E, Object> chain;

  ChainKeys(SequencedMap<E, Object> chain) {
    super(chain);
    this.chain = chain;
  }

  public SequencedSet<E> reversed() {
    return new ChainKeys<E>(chain.reversed());
  }
}
