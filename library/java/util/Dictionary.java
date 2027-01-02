package java.util;

/** What a Hashtable had before there were maps. */
public interface Dictionary<K, V> {
  int size();

  boolean isEmpty();

  Enumeration<K> keys();

  Enumeration<V> elements();

  V get(Object key);

  V put(K key, V value);

  V remove(Object key);

  boolean remove(Object key, Object value);
}
