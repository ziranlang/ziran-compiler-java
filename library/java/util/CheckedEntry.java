package java.util;

class CheckedEntry<K, V> extends MapEntry<K, V> {
  final CheckedMap<K, V> owner;

  CheckedEntry(CheckedMap<K, V> owner, K key, V value) {
    super(key, value);
    this.owner = owner;
  }

  public V setValue(V next) {
    owner.map.put(key, owner.checked(next));
    return super.setValue(next);
  }
}
