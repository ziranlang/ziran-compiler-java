package java.util;

import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;

/** What the maps share. A map only has to find, add and remove an entry and to walk them. */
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

  abstract MapEntry<K, V> find(Object key);

  abstract Iterator<Map.Entry<K, V>> entries();

  public abstract int size();

  public abstract V put(K key, V value);

  public abstract V remove(Object key);

  public abstract void clear();

  /** A map that orders its entries by their use hears of each one. */
  void used(MapEntry<K, V> entry) {
  }

  public boolean isEmpty() {
    return size() == 0;
  }

  public V get(Object key) {
    MapEntry<K, V> entry = find(key);
    if (entry == null) return null;
    used(entry);
    return entry.value;
  }

  public V getOrDefault(Object key, V other) {
    MapEntry<K, V> entry = find(key);
    if (entry == null) return other;
    used(entry);
    return entry.value;
  }

  public boolean containsKey(Object key) {
    return find(key) != null;
  }

  public boolean containsValue(Object value) {
    return values().contains(value);
  }

  public V putIfAbsent(K key, V value) {
    V old = get(key);
    if (old == null) put(key, value);
    return old;
  }

  public void putAll(Map<K, V> other) {
    Iterator<Map.Entry<K, V>> each = other.entrySet().iterator();
    while (each.hasNext()) {
      Map.Entry<K, V> entry = each.next();
      put(entry.getKey(), entry.getValue());
    }
  }

  public boolean remove(Object key, Object value) {
    MapEntry<K, V> entry = find(key);
    if (entry == null || !(value == null ? entry.value == null : value.equals(entry.value))) {
      return false;
    }
    remove(key);
    return true;
  }

  public V replace(K key, V value) {
    MapEntry<K, V> entry = find(key);
    if (entry == null) return null;
    used(entry);
    return entry.setValue(value);
  }

  public boolean replace(K key, V old, V value) {
    MapEntry<K, V> entry = find(key);
    if (entry == null || !(old == null ? entry.value == null : old.equals(entry.value))) {
      return false;
    }
    used(entry);
    entry.setValue(value);
    return true;
  }

  public void replaceAll(BiFunction<K, V, V> change) {
    Iterator<Map.Entry<K, V>> each = entries();
    while (each.hasNext()) {
      Map.Entry<K, V> entry = each.next();
      entry.setValue(change.apply(entry.getKey(), entry.getValue()));
    }
  }

  public void forEach(BiConsumer<K, V> action) {
    Iterator<Map.Entry<K, V>> each = entries();
    while (each.hasNext()) {
      Map.Entry<K, V> entry = each.next();
      action.accept(entry.getKey(), entry.getValue());
    }
  }

  public V computeIfAbsent(K key, Function<K, V> make) {
    V old = get(key);
    if (old != null) return old;
    V value = make.apply(key);
    if (value != null) put(key, value);
    return value;
  }

  public V computeIfPresent(K key, BiFunction<K, V, V> change) {
    V old = get(key);
    if (old == null) return null;
    V value = change.apply(key, old);
    if (value == null) remove(key);
    else put(key, value);
    return value;
  }

  public V compute(K key, BiFunction<K, V, V> change) {
    V value = change.apply(key, get(key));
    if (value == null) remove(key);
    else put(key, value);
    return value;
  }

  public V merge(K key, V value, BiFunction<V, V, V> join) {
    if (value == null) throw new NullPointerException();
    V old = get(key);
    V next = old == null ? value : join.apply(old, value);
    if (next == null) remove(key);
    else put(key, next);
    return next;
  }

  public Set<K> keySet() {
    return new MapKeys<K>((Map<K, Object>) this);
  }

  public Collection<V> values() {
    return new MapValues<V>((Map<Object, V>) this);
  }

  public Set<Map.Entry<K, V>> entrySet() {
    return new MapEntries<K, V>(this);
  }

  public boolean equals(Object other) {
    if (other == this) return true;
    if (!(other instanceof Map)) return false;
    Map<K, V> map = (Map<K, V>) other;
    if (map.size() != size()) return false;
    Iterator<Map.Entry<K, V>> each = entries();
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
    Iterator<Map.Entry<K, V>> each = entries();
    while (each.hasNext()) {
      hash += each.next().hashCode();
    }
    return hash;
  }

  public String toString() {
    StringBuilder out = new StringBuilder("{");
    Iterator<Map.Entry<K, V>> each = entries();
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
