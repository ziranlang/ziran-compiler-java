package java.util;

/** Values in an order that nobody can change through it. */
class FixedSequence<E> extends FixedCollection<E> implements SequencedCollection<E> {
  final SequencedCollection<E> sequence;

  FixedSequence(SequencedCollection<E> values) {
    super(values);
    sequence = values;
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

  public SequencedCollection<E> reversed() {
    return new FixedSequence<E>(sequence.reversed());
  }
}
