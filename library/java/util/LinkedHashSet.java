package java.util;

public class LinkedHashSet<E> extends HashSet<E> implements SequencedSet<E> {
  final LinkedHashMap<E, Object> chain;

  public LinkedHashSet() {
    this(16);
  }

  public LinkedHashSet(int capacity) {
    super(new LinkedHashMap<E, Object>(capacity));
    chain = (LinkedHashMap<E, Object>) map;
  }

  public LinkedHashSet(int capacity, float load) {
    this(capacity);
  }

  public LinkedHashSet(Collection<E> other) {
    this(Math.max(2 * other.size(), 11));
    addAll(other);
  }

  public static <T> LinkedHashSet<T> newLinkedHashSet(int count) {
    if (count < 0) {
      throw new IllegalArgumentException("Negative number of elements: " + count);
    }
    return new LinkedHashSet<T>(HashMap.room(count));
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

  public Object clone() {
    return new LinkedHashSet<E>((Collection<E>) this);
  }
}
