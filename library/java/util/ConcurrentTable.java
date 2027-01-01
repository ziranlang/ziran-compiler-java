package java.util;

import java.util.Objects;

/** The table of a ConcurrentHashMap: no null, and a walk that goes on while it changes. */
public class ConcurrentTable<K, V> extends HashMap<K, V> {
  public ConcurrentTable() {
    super();
  }

  public ConcurrentTable(int capacity) {
    super(capacity);
  }

  public V put(K key, V value) {
    Objects.requireNonNull(key);
    Objects.requireNonNull(value);
    V old = super.put(key, value);
    /* This table grows with the entry that fills it to three quarters. */
    if (old == null && count >= table.length - (table.length >>> 2)) grow();
    return old;
  }

  public V get(Object key) {
    return super.get(Objects.requireNonNull(key));
  }

  public boolean containsKey(Object key) {
    return super.containsKey(Objects.requireNonNull(key));
  }

  public boolean containsValue(Object value) {
    return super.containsValue(Objects.requireNonNull(value));
  }

  public V remove(Object key) {
    return super.remove(Objects.requireNonNull(key));
  }

  Iterator<Map.Entry<K, V>> entries() {
    return new ConcurrentCursor<K, V>(this);
  }
}
