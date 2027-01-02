package java.util;

/** A table of chains with the sizes, and so with the order, of the one in the JDK. */
public class Hashtable<K, V> extends EntryMap<K, V> implements Dictionary<K, V> {
  Object[] table;
  int count;
  int changes;

  public Hashtable() {
    table = new Object[11];
  }

  public Hashtable(int capacity) {
    if (capacity < 0) throw new IllegalArgumentException("Illegal Capacity: " + capacity);
    table = new Object[capacity == 0 ? 1 : capacity];
  }

  public Hashtable(int capacity, float load) {
    this(capacity);
  }

  public Hashtable(Map<K, V> other) {
    this(Math.max(2 * other.size(), 11));
    putAll(other);
  }

  private static int place(int hash, int length) {
    return (hash & 0x7fffffff) % length;
  }

  MapEntry<K, V> find(Object key) {
    int hash = key.hashCode();
    HashEntry<K, V> entry = (HashEntry<K, V>) table[place(hash, table.length)];
    while (entry != null && !(entry.hash == hash && key.equals(entry.key))) {
      entry = entry.next;
    }
    return entry;
  }

  private void grow() {
    Object[] larger = new Object[table.length * 2 + 1];
    for (int i = table.length - 1; i >= 0; i--) {
      HashEntry<K, V> entry = (HashEntry<K, V>) table[i];
      while (entry != null) {
        HashEntry<K, V> next = entry.next;
        int at = place(entry.hash, larger.length);
        entry.next = (HashEntry<K, V>) larger[at];
        larger[at] = entry;
        entry = next;
      }
    }
    table = larger;
  }

  public int size() {
    return count;
  }

  public V put(K key, V value) {
    if (value == null) throw new NullPointerException();
    MapEntry<K, V> known = find(key);
    if (known != null) return known.setValue(value);
    if (count >= (int) (table.length * 0.75f)) grow();
    HashEntry<K, V> entry = new HashEntry<K, V>(key.hashCode(), key, value);
    int at = place(entry.hash, table.length);
    entry.next = (HashEntry<K, V>) table[at];
    table[at] = entry;
    count++;
    changes++;
    return null;
  }

  public V remove(Object key) {
    MapEntry<K, V> known = find(key);
    if (known == null) return null;
    int at = place(key.hashCode(), table.length);
    HashEntry<K, V> entry = (HashEntry<K, V>) table[at];
    if (entry == known) {
      table[at] = entry.next;
    } else {
      while (entry.next != known) entry = entry.next;
      entry.next = entry.next.next;
    }
    count--;
    changes++;
    return known.value;
  }

  public void clear() {
    table = new Object[table.length];
    count = 0;
    changes++;
  }

  public boolean contains(Object value) {
    if (value == null) throw new NullPointerException();
    return containsValue(value);
  }

  public Enumeration<K> keys() {
    return new CursorEnumeration<K>(keySet().iterator());
  }

  public Enumeration<V> elements() {
    return new CursorEnumeration<V>(values().iterator());
  }

  Iterator<Map.Entry<K, V>> entries() {
    return new TableCursor<K, V>(this);
  }

  public Object clone() {
    Hashtable<K, V> copy = new Hashtable<K, V>(table.length);
    for (int i = 0; i < table.length; i++) {
      copy.table[i] = copied((HashEntry<K, V>) table[i]);
    }
    copy.count = count;
    return copy;
  }

  private static <A, B> HashEntry<A, B> copied(HashEntry<A, B> entry) {
    if (entry == null) return null;
    HashEntry<A, B> copy = new HashEntry<A, B>(entry.hash, entry.key, entry.value);
    copy.next = copied(entry.next);
    return copy;
  }
}
