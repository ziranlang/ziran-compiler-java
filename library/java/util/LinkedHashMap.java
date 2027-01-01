package java.util;

public class LinkedHashMap<K, V> extends HashMap<K, V>
    implements SequencedMap<K, V> {
  HashEntry<K, V> first;
  HashEntry<K, V> last;
  boolean byUse;

  public LinkedHashMap() {
    super();
  }

  public LinkedHashMap(int capacity) {
    super(capacity);
  }

  public LinkedHashMap(int capacity, float load) {
    super(capacity);
  }

  public LinkedHashMap(int capacity, float load, boolean byUse) {
    super(capacity);
    this.byUse = byUse;
  }

  public LinkedHashMap(Map<K, V> other) {
    super();
    putAll(other);
  }

  public static <A, B> LinkedHashMap<A, B> newLinkedHashMap(int count) {
    if (count < 0) {
      throw new IllegalArgumentException("Negative number of mappings: " + count);
    }
    return new LinkedHashMap<A, B>(room(count));
  }

  /** A subclass says here whether the oldest entry goes when one comes. */
  protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
    return false;
  }

  private void append(HashEntry<K, V> entry) {
    entry.before = last;
    entry.after = null;
    if (last == null) first = entry;
    else last.after = entry;
    last = entry;
  }

  void added(HashEntry<K, V> entry) {
    append(entry);
    if (removeEldestEntry(first)) remove(first.key);
  }

  void removed(HashEntry<K, V> entry) {
    if (entry.before == null) first = entry.after;
    else entry.before.after = entry.after;
    if (entry.after == null) last = entry.before;
    else entry.after.before = entry.before;
  }

  void used(MapEntry<K, V> entry) {
    if (!byUse || entry == last) return;
    HashEntry<K, V> moved = (HashEntry<K, V>) entry;
    removed(moved);
    append(moved);
    changes++;
  }

  public void clear() {
    super.clear();
    first = null;
    last = null;
  }

  Iterator<Map.Entry<K, V>> entries() {
    return new ChainCursor<K, V>(this, false);
  }

  private Map.Entry<K, V> poll(HashEntry<K, V> entry) {
    if (entry != null) remove(entry.key);
    return FixedEntry.of(entry);
  }

  public Map.Entry<K, V> firstEntry() {
    return FixedEntry.of(first);
  }

  public Map.Entry<K, V> lastEntry() {
    return FixedEntry.of(last);
  }

  public Map.Entry<K, V> pollFirstEntry() {
    return poll(first);
  }

  public Map.Entry<K, V> pollLastEntry() {
    return poll(last);
  }

  public V putFirst(K key, V value) {
    V old = put(key, value);
    HashEntry<K, V> entry = (HashEntry<K, V>) find(key);
    if (entry != first) {
      removed(entry);
      entry.before = null;
      entry.after = first;
      first.before = entry;
      first = entry;
      changes++;
    }
    return old;
  }

  public V putLast(K key, V value) {
    V old = put(key, value);
    HashEntry<K, V> entry = (HashEntry<K, V>) find(key);
    if (entry != last) {
      removed(entry);
      append(entry);
      changes++;
    }
    return old;
  }

  public SequencedMap<K, V> reversed() {
    return new ReversedMap<K, V>(this);
  }

  public Object clone() {
    LinkedHashMap<K, V> copy = new LinkedHashMap<K, V>((Map<K, V>) this);
    copy.byUse = byUse;
    return copy;
  }
}
