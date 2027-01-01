package java.util;

/** A map for programs to extend: entrySet() is enough for one that nobody changes. */
public abstract class AbstractMap<K, V> implements Map<K, V> {
  public static class SimpleEntry<K, V> extends MapEntry<K, V> {
    public SimpleEntry(K key, V value) {
      super(key, value);
    }

    public SimpleEntry(Map.Entry<K, V> entry) {
      super(entry.getKey(), entry.getValue());
    }
  }

  public static class SimpleImmutableEntry<K, V> extends FixedEntry<K, V> {
    public SimpleImmutableEntry(K key, V value) {
      super(key, value);
    }

    public SimpleImmutableEntry(Map.Entry<K, V> entry) {
      super(entry.getKey(), entry.getValue());
    }
  }

  public abstract Set<Map.Entry<K, V>> entrySet();

  private Map.Entry<K, V> entry(Object key) {
    Iterator<Map.Entry<K, V>> each = entrySet().iterator();
    while (each.hasNext()) {
      Map.Entry<K, V> entry = each.next();
      if (key == null ? entry.getKey() == null : key.equals(entry.getKey())) return entry;
    }
    return null;
  }

  public int size() {
    return entrySet().size();
  }

  public boolean isEmpty() {
    return size() == 0;
  }

  public V get(Object key) {
    Map.Entry<K, V> found = entry(key);
    return found == null ? null : found.getValue();
  }

  public boolean containsKey(Object key) {
    return entry(key) != null;
  }

  public boolean containsValue(Object value) {
    return values().contains(value);
  }

  public V put(K key, V value) {
    throw new UnsupportedOperationException();
  }

  public void putAll(Map<K, V> other) {
    Iterator<Map.Entry<K, V>> each = other.entrySet().iterator();
    while (each.hasNext()) {
      Map.Entry<K, V> entry = each.next();
      put(entry.getKey(), entry.getValue());
    }
  }

  public V remove(Object key) {
    Iterator<Map.Entry<K, V>> each = entrySet().iterator();
    while (each.hasNext()) {
      Map.Entry<K, V> entry = each.next();
      if (key == null ? entry.getKey() == null : key.equals(entry.getKey())) {
        V value = entry.getValue();
        each.remove();
        return value;
      }
    }
    return null;
  }

  public void clear() {
    entrySet().clear();
  }

  public Set<K> keySet() {
    return new MapKeys<K>((Map<K, Object>) this);
  }

  public Collection<V> values() {
    return new MapValues<V>((Map<Object, V>) this);
  }

  public boolean equals(Object other) {
    if (other == this) return true;
    if (!(other instanceof Map)) return false;
    Map<K, V> map = (Map<K, V>) other;
    if (map.size() != size()) return false;
    Iterator<Map.Entry<K, V>> each = entrySet().iterator();
    while (each.hasNext()) {
      Map.Entry<K, V> entry = each.next();
      V value = entry.getValue();
      V given = map.get(entry.getKey());
      if (value == null ? given != null || !map.containsKey(entry.getKey()) : !value.equals(given)) {
        return false;
      }
    }
    return true;
  }

  public int hashCode() {
    int hash = 0;
    Iterator<Map.Entry<K, V>> each = entrySet().iterator();
    while (each.hasNext()) {
      hash += each.next().hashCode();
    }
    return hash;
  }

  public String toString() {
    StringBuilder out = new StringBuilder("{");
    Iterator<Map.Entry<K, V>> each = entrySet().iterator();
    boolean first = true;
    while (each.hasNext()) {
      Map.Entry<K, V> entry = each.next();
      if (!first) out.append(", ");
      first = false;
      K key = entry.getKey();
      V value = entry.getValue();
      out.append(key == this ? "(this Map)" : String.valueOf(key));
      out.append("=");
      out.append(value == this ? "(this Map)" : String.valueOf(value));
    }
    return out.append("}").toString();
  }
}
