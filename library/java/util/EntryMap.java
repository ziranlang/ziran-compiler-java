package java.util;

import java.util.function.BiConsumer;
import java.util.function.BiFunction;

/** What the maps of this package share. A map only has to find, add and remove an entry and
 * to walk them. */
abstract class EntryMap<K, V> extends AbstractMap<K, V> {
  abstract MapEntry<K, V> find(Object key);

  abstract Iterator<Map.Entry<K, V>> entries();

  public abstract int size();

  public abstract V put(K key, V value);

  public abstract V remove(Object key);

  public abstract void clear();

  /** A map that orders its entries by their use hears of each one. */
  void used(MapEntry<K, V> entry) {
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
