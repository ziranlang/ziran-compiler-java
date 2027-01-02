package java.util;

/** A map that tells its keys and values apart as objects, not by what they hold. */
public class IdentityHashMap<K, V> extends EntryMap<K, V> {
  Object[] table = new Object[32];
  int count;
  int changes;

  public IdentityHashMap() {
  }

  public IdentityHashMap(int expected) {
    if (expected < 0) {
      throw new IllegalArgumentException("expectedMaxSize is negative: " + expected);
    }
  }

  public IdentityHashMap(Map<K, V> other) {
    putAll(other);
  }

  private static int hash(Object key) {
    int hash = System.identityHashCode(key);
    return hash ^ hash >>> 16;
  }

  HashEntry<K, V> find(Object key) {
    int hash = hash(key);
    HashEntry<K, V> entry = (HashEntry<K, V>) table[hash & table.length - 1];
    while (entry != null && entry.key != key) entry = entry.next;
    return entry;
  }

  public int size() {
    return count;
  }

  public V put(K key, V value) {
    HashEntry<K, V> known = find(key);
    if (known != null) return known.setValue(value);
    if (count >= table.length) grow();
    HashEntry<K, V> entry = new IdentityEntry<K, V>(hash(key), key, value);
    int at = entry.hash & table.length - 1;
    entry.next = (HashEntry<K, V>) table[at];
    table[at] = entry;
    count++;
    changes++;
    return null;
  }

  private void grow() {
    Object[] old = table;
    table = new Object[old.length * 2];
    for (int i = 0; i < old.length; i++) {
      HashEntry<K, V> entry = (HashEntry<K, V>) old[i];
      while (entry != null) {
        HashEntry<K, V> next = entry.next;
        int at = entry.hash & table.length - 1;
        entry.next = (HashEntry<K, V>) table[at];
        table[at] = entry;
        entry = next;
      }
    }
  }

  public V remove(Object key) {
    int at = hash(key) & table.length - 1;
    HashEntry<K, V> entry = (HashEntry<K, V>) table[at];
    HashEntry<K, V> before = null;
    while (entry != null && entry.key != key) {
      before = entry;
      entry = entry.next;
    }
    if (entry == null) return null;
    if (before == null) {
      table[at] = entry.next;
    } else {
      before.next = entry.next;
    }
    count--;
    changes++;
    return entry.value;
  }

  public boolean remove(Object key, Object value) {
    HashEntry<K, V> entry = find(key);
    if (entry == null || entry.value != value) return false;
    remove(key);
    return true;
  }

  public boolean replace(K key, V old, V value) {
    HashEntry<K, V> entry = find(key);
    if (entry == null || entry.value != old) return false;
    entry.setValue(value);
    return true;
  }

  public boolean containsValue(Object value) {
    Iterator<Map.Entry<K, V>> each = entries();
    while (each.hasNext()) {
      if (each.next().getValue() == value) return true;
    }
    return false;
  }

  public void clear() {
    table = new Object[32];
    count = 0;
    changes++;
  }

  Iterator<Map.Entry<K, V>> entries() {
    return new IdentityCursor<K, V>(this);
  }

  public boolean equals(Object other) {
    if (other == this) return true;
    if (!(other instanceof IdentityHashMap)) return super.equals(other);
    IdentityHashMap<K, V> map = (IdentityHashMap<K, V>) other;
    if (map.count != count) return false;
    Iterator<Map.Entry<K, V>> each = entries();
    while (each.hasNext()) {
      Map.Entry<K, V> entry = each.next();
      HashEntry<K, V> same = map.find(entry.getKey());
      if (same == null || same.value != entry.getValue()) return false;
    }
    return true;
  }

  public Object clone() {
    return new IdentityHashMap<K, V>(this);
  }
}
