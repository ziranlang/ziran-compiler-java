package java.util;

class MapValues<V> extends AbstractCollection<V> {
  final Map<Object, V> map;

  MapValues(Map<Object, V> map) {
    this.map = map;
  }

  public int size() {
    return map.size();
  }

  public void clear() {
    map.clear();
  }

  public Iterator<V> iterator() {
    return new ValueCursor<V>(map.entrySet().iterator());
  }
}
