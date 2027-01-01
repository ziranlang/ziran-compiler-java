package java.util;

import java.util.ConcurrentModificationException;
import java.util.NoSuchElementException;

/** The entries of a Hashtable, which begins at the end of its table. */
class TableCursor<K, V> implements Iterator<Map.Entry<K, V>> {
  final Hashtable<K, V> map;
  HashEntry<K, V> next;
  HashEntry<K, V> last;
  int index;
  int changes;

  TableCursor(Hashtable<K, V> map) {
    this.map = map;
    index = map.table.length;
    changes = map.changes;
    step();
  }

  private void step() {
    while (next == null && index > 0) {
      next = (HashEntry<K, V>) map.table[--index];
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
    step();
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
