package java.util;

import java.util.Comparator;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;

public interface Map<K, V> {
  interface Entry<K, V> {
    K getKey();

    V getValue();

    V setValue(V value);

    static <A, B> Map.Entry<A, B> copyOf(Map.Entry<A, B> entry) {
      return Map.entry(entry.getKey(), entry.getValue());
    }

    static <A, B> Comparator<Map.Entry<A, B>> comparingByKey() {
      return (a, b) -> Sorting.compare(a.getKey(), b.getKey(), null);
    }

    static <A, B> Comparator<Map.Entry<A, B>> comparingByKey(Comparator<A> order) {
      return (a, b) -> order.compare(a.getKey(), b.getKey());
    }

    static <A, B> Comparator<Map.Entry<A, B>> comparingByValue() {
      return (a, b) -> Sorting.compare(a.getValue(), b.getValue(), null);
    }

    static <A, B> Comparator<Map.Entry<A, B>> comparingByValue(Comparator<B> order) {
      return (a, b) -> order.compare(a.getValue(), b.getValue());
    }
  }

  int size();

  boolean isEmpty();

  V get(Object key);

  default V getOrDefault(Object key, V other) {
    V value = get(key);
    return value != null || containsKey(key) ? value : other;
  }

  V put(K key, V value);

  default V putIfAbsent(K key, V value) {
    V old = get(key);
    if (old == null) put(key, value);
    return old;
  }

  void putAll(Map<K, V> other);

  V remove(Object key);

  default boolean remove(Object key, Object value) {
    V old = get(key);
    if (!(value == null ? old == null && containsKey(key) : value.equals(old))) return false;
    remove(key);
    return true;
  }

  default V replace(K key, V value) {
    return containsKey(key) ? put(key, value) : null;
  }

  default boolean replace(K key, V old, V value) {
    V now = get(key);
    if (!(old == null ? now == null && containsKey(key) : old.equals(now))) return false;
    put(key, value);
    return true;
  }

  default void replaceAll(BiFunction<K, V, V> change) {
    Iterator<Map.Entry<K, V>> each = entrySet().iterator();
    while (each.hasNext()) {
      Map.Entry<K, V> entry = each.next();
      entry.setValue(change.apply(entry.getKey(), entry.getValue()));
    }
  }

  boolean containsKey(Object key);

  boolean containsValue(Object value);

  void clear();

  Set<K> keySet();

  Collection<V> values();

  Set<Map.Entry<K, V>> entrySet();

  default void forEach(BiConsumer<K, V> action) {
    Iterator<Map.Entry<K, V>> each = entrySet().iterator();
    while (each.hasNext()) {
      Map.Entry<K, V> entry = each.next();
      action.accept(entry.getKey(), entry.getValue());
    }
  }

  default V computeIfAbsent(K key, Function<K, V> make) {
    V old = get(key);
    if (old != null) return old;
    V value = make.apply(key);
    if (value != null) put(key, value);
    return value;
  }

  default V computeIfPresent(K key, BiFunction<K, V, V> change) {
    V old = get(key);
    if (old == null) return null;
    V value = change.apply(key, old);
    if (value == null) remove(key);
    else put(key, value);
    return value;
  }

  default V compute(K key, BiFunction<K, V, V> change) {
    V value = change.apply(key, get(key));
    if (value == null) remove(key);
    else put(key, value);
    return value;
  }

  default V merge(K key, V value, BiFunction<V, V, V> join) {
    if (value == null) throw new NullPointerException();
    V old = get(key);
    V next = old == null ? value : join.apply(old, value);
    if (next == null) remove(key);
    else put(key, next);
    return next;
  }

  static <A, B> Map.Entry<A, B> entry(A key, B value) {
    if (key == null || value == null) throw new NullPointerException();
    return new FixedEntry<A, B>(key, value);
  }

  static <A, B> Map<A, B> ofEntries(Map.Entry<A, B>... entries) {
    LinkedHashMap<A, B> out = new LinkedHashMap<A, B>();
    for (int i = 0; i < entries.length; i++) {
      if (out.put(entries[i].getKey(), entries[i].getValue()) != null) {
        throw new IllegalArgumentException("duplicate key: " + entries[i].getKey());
      }
    }
    return new FixedMap<A, B>(out);
  }

  static <A, B> Map<A, B> copyOf(Map<A, B> other) {
    return new FixedMap<A, B>(new LinkedHashMap<A, B>(other));
  }

  static <A, B> Map<A, B> of(Object... pairs) {
    LinkedHashMap<A, B> out = new LinkedHashMap<A, B>();
    for (int i = 0; i < pairs.length; i += 2) {
      if (pairs[i] == null || pairs[i + 1] == null) throw new NullPointerException();
      if (out.put((A) pairs[i], (B) pairs[i + 1]) != null) {
        throw new IllegalArgumentException("duplicate key: " + pairs[i]);
      }
    }
    return new FixedMap<A, B>(out);
  }
}
