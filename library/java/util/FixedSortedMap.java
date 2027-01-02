package java.util;

import java.util.Comparator;

/** A sorted map that nobody can change through it. */
class FixedSortedMap<K, V> extends FixedSequencedMap<K, V> implements SortedMap<K, V> {
  final SortedMap<K, V> sorted;

  FixedSortedMap(SortedMap<K, V> map) {
    super(map);
    sorted = map;
  }

  public Comparator<K> comparator() {
    return sorted.comparator();
  }

  public K firstKey() {
    return sorted.firstKey();
  }

  public K lastKey() {
    return sorted.lastKey();
  }

  public SortedMap<K, V> headMap(K to) {
    return new FixedSortedMap<K, V>(sorted.headMap(to));
  }

  public SortedMap<K, V> tailMap(K from) {
    return new FixedSortedMap<K, V>(sorted.tailMap(from));
  }

  public SortedMap<K, V> subMap(K from, K to) {
    return new FixedSortedMap<K, V>(sorted.subMap(from, to));
  }

  public SortedMap<K, V> reversed() {
    return new FixedSortedMap<K, V>(sorted.reversed());
  }
}
