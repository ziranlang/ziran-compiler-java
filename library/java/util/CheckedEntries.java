package java.util;

class CheckedEntries<K, V> implements Iterator<Map.Entry<K, V>> {
  final CheckedMap<K, V> owner;
  final Iterator<Map.Entry<K, V>> each;

  CheckedEntries(CheckedMap<K, V> owner) {
    this.owner = owner;
    each = owner.map.entrySet().iterator();
  }

  public boolean hasNext() {
    return each.hasNext();
  }

  public Map.Entry<K, V> next() {
    Map.Entry<K, V> entry = each.next();
    return new CheckedEntry<K, V>(owner, entry.getKey(), entry.getValue());
  }

  public void remove() {
    each.remove();
  }
}
