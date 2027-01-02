package java.util.concurrent;

import java.util.Comparator;
import java.util.ConcurrentTree;
import java.util.Map;
import java.util.SortedMap;

/** A sorted map that several threads can change. It is a tree here. */
public class ConcurrentSkipListMap<K, V> extends ConcurrentTree<K, V> {
  public ConcurrentSkipListMap() {
    super(null);
  }

  public ConcurrentSkipListMap(Comparator<K> order) {
    super(order);
  }

  public ConcurrentSkipListMap(Map<K, V> other) {
    super(null);
    putAll(other);
  }

  public ConcurrentSkipListMap(SortedMap<K, V> other) {
    super(other.comparator());
    putAll(other);
  }

  public ConcurrentSkipListMap<K, V> clone() {
    return new ConcurrentSkipListMap<K, V>((SortedMap<K, V>) this);
  }
}
