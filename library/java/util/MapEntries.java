package java.util;

class MapEntries<K, V> extends AbstractSet<Map.Entry<K, V>> {
  final AbstractMap<K, V> map;

  MapEntries(AbstractMap<K, V> map) {
    this.map = map;
  }

  public int size() {
    return map.size();
  }

  public void clear() {
    map.clear();
  }

  public boolean contains(Object value) {
    if (!(value instanceof Map.Entry)) return false;
    Map.Entry<K, V> entry = (Map.Entry<K, V>) value;
    MapEntry<K, V> own = map.find(entry.getKey());
    return own != null && own.equals(entry);
  }

  public Iterator<Map.Entry<K, V>> iterator() {
    return map.entries();
  }
}
