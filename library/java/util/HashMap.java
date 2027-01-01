package java.util;

/** A table of chains that grows like the one of the JDK, which gives the same order. */
public class HashMap<K, V> extends AbstractMap<K, V> {
  Object[] table;
  int count;
  int changes;
  /** The length of the first table. */
  int start = 16;

  public HashMap() {
  }

  public HashMap(int capacity) {
    if (capacity < 0) {
      throw new IllegalArgumentException("Illegal initial capacity: " + capacity);
    }
    start = power(capacity);
  }

  public HashMap(int capacity, float load) {
    start = power(capacity);
  }

  public HashMap(Map<K, V> other) {
    start = power(room(other.size()));
    putAll(other);
  }

  public static <A, B> HashMap<A, B> newHashMap(int count) {
    if (count < 0) {
      throw new IllegalArgumentException("Negative number of mappings: " + count);
    }
    return new HashMap<A, B>(room(count));
  }

  /** The smallest power of two that is not below SIZE. */
  static int power(int size) {
    int power = 1;
    while (power < size) power <<= 1;
    return power;
  }

  /** The capacity that holds COUNT entries without growing. */
  static int room(int count) {
    return (int) Math.ceil(count / 0.75);
  }

  static int hash(Object key) {
    if (key == null) return 0;
    int hash = key.hashCode();
    return hash ^ hash >>> 16;
  }

  void added(HashEntry<K, V> entry) {
  }

  void removed(HashEntry<K, V> entry) {
  }

  public int size() {
    return count;
  }

  MapEntry<K, V> find(Object key) {
    if (count == 0) return null;
    int hash = hash(key);
    HashEntry<K, V> entry = (HashEntry<K, V>) table[hash & (table.length - 1)];
    while (entry != null) {
      if (entry.hash == hash && (key == null ? entry.key == null : key.equals(entry.key))) {
        return entry;
      }
      entry = entry.next;
    }
    return null;
  }

  private void place(Object[] target, HashEntry<K, V> entry) {
    int at = entry.hash & (target.length - 1);
    HashEntry<K, V> last = (HashEntry<K, V>) target[at];
    if (last == null) {
      target[at] = entry;
      return;
    }
    while (last.next != null) last = last.next;
    last.next = entry;
  }

  private void grow() {
    Object[] larger = new Object[table.length * 2];
    for (int i = 0; i < table.length; i++) {
      HashEntry<K, V> entry = (HashEntry<K, V>) table[i];
      while (entry != null) {
        HashEntry<K, V> next = entry.next;
        entry.next = null;
        place(larger, entry);
        entry = next;
      }
    }
    table = larger;
  }

  public V put(K key, V value) {
    MapEntry<K, V> known = find(key);
    if (known != null) {
      V old = known.value;
      known.value = value;
      used(known);
      return old;
    }
    if (table == null) table = new Object[start];
    HashEntry<K, V> entry = new HashEntry<K, V>(hash(key), key, value);
    place(table, entry);
    count++;
    changes++;
    if (count > (int) (table.length * 0.75f)) grow();
    added(entry);
    return null;
  }

  public void putAll(Map<K, V> other) {
    int size = other.size();
    if (table == null) start = Math.max(start, power(room(size)));
    while (table != null && size > (int) (table.length * 0.75f)) grow();
    super.putAll(other);
  }

  public V remove(Object key) {
    if (count == 0) return null;
    int hash = hash(key);
    int at = hash & (table.length - 1);
    HashEntry<K, V> before = null;
    HashEntry<K, V> entry = (HashEntry<K, V>) table[at];
    while (entry != null) {
      if (entry.hash == hash && (key == null ? entry.key == null : key.equals(entry.key))) {
        if (before == null) table[at] = entry.next;
        else before.next = entry.next;
        count--;
        changes++;
        removed(entry);
        return entry.value;
      }
      before = entry;
      entry = entry.next;
    }
    return null;
  }

  public void clear() {
    if (table != null) table = new Object[table.length];
    count = 0;
    changes++;
  }

  Iterator<Map.Entry<K, V>> entries() {
    return new HashCursor<K, V>(this);
  }

  public Object clone() {
    return new HashMap<K, V>((Map<K, V>) this);
  }
}
