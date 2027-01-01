package java.util;

public class HashSet<E> extends MapKeys<E> {
  public HashSet() {
    super(new HashMap<E, Object>());
  }

  public HashSet(int capacity) {
    super(new HashMap<E, Object>(capacity));
  }

  public HashSet(int capacity, float load) {
    super(new HashMap<E, Object>(capacity));
  }

  public HashSet(Collection<E> other) {
    super(new HashMap<E, Object>(HashMap.room(Math.max(other.size(), 12))));
    addAll(other);
  }

  /** The set of a subclass, which brings its own map. */
  HashSet(Map<E, Object> map) {
    super(map);
  }

  public boolean add(E value) {
    return map.put(value, Boolean.TRUE) == null;
  }

  public boolean remove(Object value) {
    return map.remove(value) != null;
  }

  public static <T> HashSet<T> newHashSet(int count) {
    if (count < 0) {
      throw new IllegalArgumentException("Negative number of elements: " + count);
    }
    return new HashSet<T>(HashMap.room(count));
  }

  public Object clone() {
    return new HashSet<E>((Collection<E>) this);
  }
}
