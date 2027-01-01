package java.util;

class LibraryEntry<K, V> extends MapEntry<K, V> {
  final LibraryStore store;

  LibraryEntry(LibraryStore store, K key, V value) {
    super(key, value);
    this.store = store;
  }

  public V setValue(V next) {
    store.write(key, next);
    return super.setValue(next);
  }
}
