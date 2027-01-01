package java.util;

/** The keys of a map. Also the base of the sets that keep their elements in a map. */
class MapKeys<E> extends AbstractSet<E> {
  final Map<E, Object> map;

  MapKeys(Map<E, Object> map) {
    this.map = map;
  }

  public int size() {
    return map.size();
  }

  public boolean contains(Object value) {
    return map.containsKey(value);
  }

  public boolean remove(Object value) {
    int size = map.size();
    map.remove(value);
    return map.size() != size;
  }

  public void clear() {
    map.clear();
  }

  public Iterator<E> iterator() {
    return new KeyCursor<E>(map.entrySet().iterator());
  }
}
