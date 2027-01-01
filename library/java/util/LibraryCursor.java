package java.util;

class LibraryCursor<K, V> implements Iterator<Map.Entry<K, V>> {
  final LibraryMap<K, V> map;
  final Iterator<K> names;
  K last;

  LibraryCursor(LibraryMap<K, V> map, Iterator<K> names) {
    this.map = map;
    this.names = names;
  }

  public boolean hasNext() {
    return names.hasNext();
  }

  public Map.Entry<K, V> next() {
    last = names.next();
    return map.find(last);
  }

  public void remove() {
    if (last == null) throw new IllegalStateException();
    map.remove(last);
    last = null;
  }
}
