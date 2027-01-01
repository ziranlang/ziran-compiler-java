package java.util;

import java.util.NoSuchElementException;

/** Walks a table that may change meanwhile. In a table that has grown, the entries of one old
 * place are in several new ones. */
class ConcurrentCursor<K, V> extends HashCursor<K, V> {
  private int start;
  private int part;

  ConcurrentCursor(ConcurrentTable<K, V> map) {
    super(map, true);
    start = map.table == null ? 0 : map.table.length;
    look();
  }

  private void look() {
    while (next == null && at < start) {
      next = (HashEntry<K, V>) map.table[at + part];
      part += start;
      if (at + part >= map.table.length) {
        at++;
        part = 0;
      }
    }
  }

  public Map.Entry<K, V> next() {
    if (next == null) throw new NoSuchElementException();
    last = next;
    next = next.next;
    look();
    return last;
  }

  public void remove() {
    if (last == null) throw new IllegalStateException();
    map.remove(last.key);
    last = null;
  }
}
