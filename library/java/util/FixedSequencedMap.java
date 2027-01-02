package java.util;

/** A map in an order that nobody can change through it. */
class FixedSequencedMap<K, V> extends FixedMap<K, V> implements SequencedMap<K, V> {
  final SequencedMap<K, V> sequence;

  FixedSequencedMap(SequencedMap<K, V> map) {
    super(map);
    sequence = map;
  }

  /** A copy of ENTRY that nobody can change, or nothing for nothing. */
  static <A, B> Map.Entry<A, B> still(Map.Entry<A, B> entry) {
    return entry == null ? null : new FixedEntry<A, B>(entry.getKey(), entry.getValue());
  }

  public Map.Entry<K, V> firstEntry() {
    return still(sequence.firstEntry());
  }

  public Map.Entry<K, V> lastEntry() {
    return still(sequence.lastEntry());
  }

  public Map.Entry<K, V> pollFirstEntry() {
    throw new UnsupportedOperationException();
  }

  public Map.Entry<K, V> pollLastEntry() {
    throw new UnsupportedOperationException();
  }

  public SequencedMap<K, V> reversed() {
    return new FixedSequencedMap<K, V>(sequence.reversed());
  }
}
