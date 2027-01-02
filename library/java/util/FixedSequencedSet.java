package java.util;

/** A set in an order that nobody can change through it. */
class FixedSequencedSet<E> extends FixedSet<E> implements SequencedSet<E> {
  final SequencedSet<E> sequence;

  FixedSequencedSet(SequencedSet<E> set) {
    super(set);
    sequence = set;
  }

  public E getFirst() {
    return sequence.getFirst();
  }

  public E getLast() {
    return sequence.getLast();
  }

  public E removeFirst() {
    throw new UnsupportedOperationException();
  }

  public E removeLast() {
    throw new UnsupportedOperationException();
  }

  public SequencedSet<E> reversed() {
    return new FixedSequencedSet<E>(sequence.reversed());
  }
}
