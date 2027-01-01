package java.util;

import java.util.Comparator;

public interface SortedMap<K, V> extends SequencedMap<K, V> {
  Comparator<K> comparator();

  K firstKey();

  K lastKey();

  SortedMap<K, V> headMap(K to);

  SortedMap<K, V> tailMap(K from);

  SortedMap<K, V> subMap(K from, K to);

  SortedMap<K, V> reversed();
}
