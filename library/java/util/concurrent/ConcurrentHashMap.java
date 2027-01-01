package java.util.concurrent;

import java.util.ConcurrentTable;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Java threads take turns here, so no step of this map is ever split. */
public class ConcurrentHashMap<K, V> extends ConcurrentTable<K, V> implements ConcurrentMap<K, V> {
  public ConcurrentHashMap() {
    super();
  }

  public ConcurrentHashMap(int capacity) {
    super(capacity + (capacity >>> 1) + 1);
  }

  public ConcurrentHashMap(Map<K, V> other) {
    super();
    putAll(other);
  }

  public long mappingCount() {
    return size();
  }

  public static <T> Set<T> newKeySet() {
    return new HashSet<T>();
  }
}
