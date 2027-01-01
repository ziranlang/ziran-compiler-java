package java.util;

import java.util.ConcurrentModificationException;
import java.util.NoSuchElementException;

class ChainCursor<K, V> implements Iterator<Map.Entry<K, V>> {
  final LinkedHashMap<K, V> map;
  HashEntry<K, V> next;
  HashEntry<K, V> last;
  final boolean down;
  int changes;

  ChainCursor(LinkedHashMap<K, V> map, boolean down) {
    this.map = map;
    this.down = down;
    next = down ? map.last : map.first;
    changes = map.changes;
  }

  public boolean hasNext() {
    return next != null;
  }

  public Map.Entry<K, V> next() {
    if (changes != map.changes) throw new ConcurrentModificationException();
    if (next == null) throw new NoSuchElementException();
    last = next;
    next = down ? next.before : next.after;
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
