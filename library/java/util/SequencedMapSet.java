package java.util;

import java.util.NoSuchElementException;

/** The same in the order of the map. */
class SequencedMapSet<E> extends MapSet<E> implements SequencedSet<E> {
  final SequencedMap<E, Boolean> sequence;

  SequencedMapSet(SequencedMap<E, Boolean> map) {
    super(map);
    sequence = map;
  }

  public E getFirst() {
    Map.Entry<E, Boolean> entry = sequence.firstEntry();
    if (entry == null) throw new NoSuchElementException();
    return entry.getKey();
  }

  public E getLast() {
    Map.Entry<E, Boolean> entry = sequence.lastEntry();
    if (entry == null) throw new NoSuchElementException();
    return entry.getKey();
  }

  public E removeFirst() {
    E value = getFirst();
    sequence.remove(value);
    return value;
  }

  public E removeLast() {
    E value = getLast();
    sequence.remove(value);
    return value;
  }

  public void addFirst(E value) {
    sequence.putFirst(value, Boolean.TRUE);
  }

  public void addLast(E value) {
    sequence.putLast(value, Boolean.TRUE);
  }

  public SequencedSet<E> reversed() {
    return sequence.reversed().sequencedKeySet();
  }
}
