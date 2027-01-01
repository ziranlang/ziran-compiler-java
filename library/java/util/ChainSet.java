package java.util;

/** A LinkedHashSet from its last element to its first. */
class ChainSet<E> extends ChainKeys<E> {
  ChainSet(SequencedMap<E, Object> chain) {
    super(chain);
  }

  public boolean add(E value) {
    return chain.put(value, Boolean.TRUE) == null;
  }

  public void addFirst(E value) {
    chain.putFirst(value, Boolean.TRUE);
  }

  public void addLast(E value) {
    chain.putLast(value, Boolean.TRUE);
  }

  public SequencedSet<E> reversed() {
    return new ChainSet<E>(chain.reversed());
  }
}
