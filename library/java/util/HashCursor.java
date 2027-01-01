package java.util;

import java.util.ConcurrentModificationException;
import java.util.NoSuchElementException;

class HashCursor<K, V> implements Iterator<Map.Entry<K, V>> {
  final HashMap<K, V> map;
  HashEntry<K, V> next;
  HashEntry<K, V> last;
  int at;
  int changes;

  HashCursor(HashMap<K, V> map) {
    this.map = map;
    changes = map.changes;
    if (map.count > 0) search();
  }

  /** For a walk that looks for its entries in another way. */
  HashCursor(HashMap<K, V> map, boolean other) {
    this.map = map;
  }

  private void search() {
    while (next == null && at < map.table.length) {
      next = (HashEntry<K, V>) map.table[at++];
    }
  }

  public boolean hasNext() {
    return next != null;
  }

  public Map.Entry<K, V> next() {
    if (changes != map.changes) throw new ConcurrentModificationException();
    if (next == null) throw new NoSuchElementException();
    last = next;
    next = next.next;
    search();
    return last;
  }

  public void remove() {
    if (last == null) throw new IllegalStateException();
    if (changes != map.changes) throw new ConcurrentModificationException();
    map.remove(last.key);
    changes = map.changes;
    last = null;
  }
}
