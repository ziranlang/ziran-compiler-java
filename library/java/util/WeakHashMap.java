package java.util;

/** A table of chains as in the JDK. An entry goes when nothing else holds its key. */
public class WeakHashMap<K, V> extends EntryMap<K, V> {
  Object[] table;
  int count;
  int changes;
  private int uses;

  public WeakHashMap() {
    table = new Object[16];
  }

  public WeakHashMap(int capacity) {
    if (capacity < 0) throw new IllegalArgumentException("Illegal Initial Capacity: " + capacity);
    table = new Object[HashMap.power(capacity)];
  }

  public WeakHashMap(int capacity, float load) {
    this(capacity);
    if (!(load > 0)) throw new IllegalArgumentException("Illegal Load factor: " + load);
  }

  public WeakHashMap(Map<K, V> other) {
    this(Math.max((int) Math.ceil(other.size() / 0.75), 16));
    putAll(other);
  }

  public static <A, B> WeakHashMap<A, B> newWeakHashMap(int count) {
    if (count < 0) throw new IllegalArgumentException("Negative number of mappings: " + count);
    return new WeakHashMap<A, B>(HashMap.room(count));
  }

  private static int hash(Object key) {
    if (key == null) return 0;
    int hash = key.hashCode();
    hash ^= hash >>> 20 ^ hash >>> 12;
    return hash ^ hash >>> 7 ^ hash >>> 4;
  }

  /** Takes away the entries whose keys are gone. */
  void sweep() {
    for (int i = 0; i < table.length; i++) {
      WeakEntry<K, V> before = null;
      WeakEntry<K, V> entry = (WeakEntry<K, V>) table[i];
      while (entry != null) {
        if (entry.gone()) {
          if (before == null) {
            table[i] = entry.next;
          } else {
            before.next = entry.next;
          }
          count--;
        } else {
          before = entry;
        }
        entry = entry.next;
      }
    }
  }

  private WeakEntry<K, V> entry(Object key) {
    int hash = hash(key);
    WeakEntry<K, V> entry = (WeakEntry<K, V>) table[hash & table.length - 1];
    while (entry != null) {
      if (entry.hash == hash && !entry.gone()) {
        K held = entry.getKey();
        if (held == key || key != null && key.equals(held)) return entry;
      }
      entry = entry.next;
    }
    return null;
  }

  MapEntry<K, V> find(Object key) {
    WeakEntry<K, V> entry = entry(key);
    return entry == null ? null : new HeldEntry<K, V>(this, entry.getKey(), entry.value);
  }

  public V get(Object key) {
    WeakEntry<K, V> entry = entry(key);
    return entry == null ? null : entry.value;
  }

  public int size() {
    if (count > 0) sweep();
    return count;
  }

  public V put(K key, V value) {
    WeakEntry<K, V> known = entry(key);
    if (known != null) return known.setValue(value);
    if (++uses % 64 == 0) sweep();
    int hash = hash(key);
    int at = hash & table.length - 1;
    table[at] = new WeakEntry<K, V>(hash, key, value, (WeakEntry<K, V>) table[at]);
    changes++;
    if (++count > (int) (table.length * 0.75f)) grow();
    return null;
  }

  private void grow() {
    sweep();
    Object[] old = table;
    table = new Object[old.length * 2];
    for (int i = 0; i < old.length; i++) {
      WeakEntry<K, V> entry = (WeakEntry<K, V>) old[i];
      while (entry != null) {
        WeakEntry<K, V> next = entry.next;
        int at = entry.hash & table.length - 1;
        entry.next = (WeakEntry<K, V>) table[at];
        table[at] = entry;
        entry = next;
      }
    }
  }

  public V remove(Object key) {
    WeakEntry<K, V> found = entry(key);
    if (found == null) return null;
    int at = found.hash & table.length - 1;
    WeakEntry<K, V> entry = (WeakEntry<K, V>) table[at];
    if (entry == found) {
      table[at] = found.next;
    } else {
      while (entry.next != found) entry = entry.next;
      entry.next = found.next;
    }
    count--;
    changes++;
    return found.value;
  }

  public void clear() {
    table = new Object[table.length];
    count = 0;
    changes++;
  }

  Iterator<Map.Entry<K, V>> entries() {
    return new WeakCursor<K, V>(this);
  }
}
