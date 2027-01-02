package java.util;

/** The set of the keys of a map that only says whether a key is there. */
class MapSet<E> extends AbstractSet<E> {
  final Map<E, Boolean> map;

  MapSet(Map<E, Boolean> map) {
    if (!map.isEmpty()) throw new IllegalArgumentException("Map is non-empty");
    this.map = map;
  }

  public void clear() {
    map.clear();
  }

  public int size() {
    return map.size();
  }

  public boolean isEmpty() {
    return map.isEmpty();
  }

  public boolean contains(Object value) {
    return map.containsKey(value);
  }

  public boolean add(E value) {
    return map.put(value, Boolean.TRUE) == null;
  }

  public boolean remove(Object value) {
    return map.remove(value) != null;
  }

  public Iterator<E> iterator() {
    return map.keySet().iterator();
  }

  public String toString() {
    return map.keySet().toString();
  }
}
