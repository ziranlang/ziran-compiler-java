package java.util;

/** A map that a library keeps. What a program changes in it is changed in the library. */
class LibraryMap<K, V> extends AbstractMap<K, V> {
  LibraryStore store;

  MapEntry<K, V> find(Object key) {
    if (key == null || !store.has(key)) return null;
    return new LibraryEntry<K, V>(store, (K) key, (V) store.read(key));
  }

  /** The entries in the order that a HashMap with the same keys has. */
  Iterator<Map.Entry<K, V>> entries() {
    HashMap<K, V> sorted = new HashMap<K, V>();
    for (Object name : store.names()) sorted.put((K) name, null);
    return new LibraryCursor<K, V>(this, sorted.keySet().iterator());
  }

  public int size() {
    return store.size();
  }

  public V put(K key, V value) {
    V old = get(key);
    store.write(key, value);
    return old;
  }

  public V remove(Object key) {
    V old = get(key);
    if (key != null) store.drop(key);
    return old;
  }

  public void clear() {
    store.clear();
  }
}
