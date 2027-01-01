package java.util;

import java.util.Comparator;
import java.util.NoSuchElementException;

/** What a TreeMap and its parts share: they only differ in the entries that they show. */
abstract class AbstractTree<K, V> extends AbstractMap<K, V> implements NavigableMap<K, V> {
  /** The nearest entry before or after KEY, or the one of KEY itself. */
  abstract TreeEntry<K, V> near(Object key, boolean before, boolean itself);

  abstract TreeEntry<K, V> end(boolean last);

  /** The entries between two keys. A bound is 0: open, 1: with its key, 2: without it. */
  abstract NavigableMap<K, V> part(int fromBound, K from, int toBound, K to);

  private static <A, B> A key(TreeEntry<A, B> entry) {
    return entry == null ? null : entry.key;
  }

  private K filled(TreeEntry<K, V> entry) {
    if (entry == null) throw new NoSuchElementException();
    return entry.key;
  }

  private Map.Entry<K, V> poll(TreeEntry<K, V> entry) {
    if (entry != null) remove(entry.key);
    return FixedEntry.of(entry);
  }

  Iterator<Map.Entry<K, V>> entries() {
    return new TreeCursor<K, V>(this);
  }

  public Map.Entry<K, V> firstEntry() {
    return FixedEntry.of(end(false));
  }

  public Map.Entry<K, V> lastEntry() {
    return FixedEntry.of(end(true));
  }

  public K firstKey() {
    return filled(end(false));
  }

  public K lastKey() {
    return filled(end(true));
  }

  public Map.Entry<K, V> pollFirstEntry() {
    return poll(end(false));
  }

  public Map.Entry<K, V> pollLastEntry() {
    return poll(end(true));
  }

  public Map.Entry<K, V> floorEntry(K key) {
    return FixedEntry.of(near(key, true, true));
  }

  public Map.Entry<K, V> lowerEntry(K key) {
    return FixedEntry.of(near(key, true, false));
  }

  public Map.Entry<K, V> ceilingEntry(K key) {
    return FixedEntry.of(near(key, false, true));
  }

  public Map.Entry<K, V> higherEntry(K key) {
    return FixedEntry.of(near(key, false, false));
  }

  public K floorKey(K key) {
    return key(near(key, true, true));
  }

  public K lowerKey(K key) {
    return key(near(key, true, false));
  }

  public K ceilingKey(K key) {
    return key(near(key, false, true));
  }

  public K higherKey(K key) {
    return key(near(key, false, false));
  }

  public NavigableMap<K, V> headMap(K to) {
    return part(0, null, 2, to);
  }

  public NavigableMap<K, V> headMap(K to, boolean inclusive) {
    return part(0, null, inclusive ? 1 : 2, to);
  }

  public NavigableMap<K, V> tailMap(K from) {
    return part(1, from, 0, null);
  }

  public NavigableMap<K, V> tailMap(K from, boolean inclusive) {
    return part(inclusive ? 1 : 2, from, 0, null);
  }

  public NavigableMap<K, V> subMap(K from, K to) {
    return part(1, from, 2, to);
  }

  public NavigableMap<K, V> subMap(K from, boolean fromInclusive, K to, boolean toInclusive) {
    return part(fromInclusive ? 1 : 2, from, toInclusive ? 1 : 2, to);
  }

  public NavigableMap<K, V> reversed() {
    return descendingMap();
  }

  public NavigableSet<K> navigableKeySet() {
    return new TreeKeys<K>((NavigableMap<K, Object>) this);
  }

  public NavigableSet<K> descendingKeySet() {
    return descendingMap().navigableKeySet();
  }
}
