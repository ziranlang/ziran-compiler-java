package java.util;

/** The set of a ConcurrentSkipListSet. */
public class ConcurrentTreeSet<E> extends TreeSet<E> implements SplitSource {
  public ConcurrentTreeSet(NavigableMap<E, Object> part) {
    super(part, true);
  }

  NavigableSet<E> keys(NavigableMap<E, Object> part) {
    return new ConcurrentTreeSet<E>(part);
  }

  public boolean contains(Object value) {
    if (value == null) throw new NullPointerException();
    return super.contains(value);
  }

  public int $traits() {
    return Spliterator.DISTINCT | Spliterator.SORTED | Spliterator.ORDERED | Spliterator.NONNULL | Spliterator.CONCURRENT;
  }
}
