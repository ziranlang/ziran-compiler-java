package java.util.concurrent;

import java.util.AbstractSet;
import java.util.ConcurrentTable;
import java.util.Iterator;
import java.util.Map;
import java.util.SplitSource;
import java.util.Spliterator;

/** The keys of a concurrent map, without adding any. */
abstract class ConcurrentKeys<K, V> extends AbstractSet<K> implements SplitSource {
  private final ConcurrentTable<K, V> table;

  ConcurrentKeys(ConcurrentTable<K, V> table) {
    this.table = table;
  }

  public int size() {
    return table.size();
  }

  public boolean isEmpty() {
    return table.isEmpty();
  }

  public boolean contains(Object key) {
    return table.containsKey(key);
  }

  public boolean remove(Object key) {
    return table.remove(key) != null;
  }

  public void clear() {
    table.clear();
  }

  public Iterator<K> iterator() {
    Iterator<Map.Entry<K, V>> each = table.entrySet().iterator();
    return new Iterator<K>() {
      public boolean hasNext() {
        return each.hasNext();
      }

      public K next() {
        return each.next().getKey();
      }

      public void remove() {
        each.remove();
      }
    };
  }

  public int $traits() {
    return Spliterator.DISTINCT | Spliterator.NONNULL | Spliterator.CONCURRENT;
  }
}
