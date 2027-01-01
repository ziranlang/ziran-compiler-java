package java.util;

class TreeEntry<K, V> extends MapEntry<K, V> {
  TreeEntry<K, V> left;
  TreeEntry<K, V> right;
  int height = 1;

  TreeEntry(K key, V value) {
    super(key, value);
  }
}
