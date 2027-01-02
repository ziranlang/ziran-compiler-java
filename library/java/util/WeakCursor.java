package java.util;

import java.util.ConcurrentModificationException;
import java.util.NoSuchElementException;

/** The entries of a WeakHashMap, which begins at the end of its table. */
class WeakCursor<K, V> implements Iterator<Map.Entry<K, V>> {
  final WeakHashMap<K, V> map;
  private WeakEntry<K, V> next;
  private WeakEntry<K, V> last;
  /** Holds the next key until the program has it. */
  private K held;
  private K lastKey;
  private int index;
  private int changes;

  WeakCursor(WeakHashMap<K, V> map) {
    this.map = map;
    index = map.size() > 0 ? map.table.length : 0;
    changes = map.changes;
    step();
  }

  private void step() {
    while (true) {
      while (next == null && index > 0) {
        next = (WeakEntry<K, V>) map.table[--index];
      }
      if (next == null) return;
      held = next.getKey();
      if (!next.gone()) return;
      next = next.next;
    }
  }

  public boolean hasNext() {
    return next != null;
  }

  public Map.Entry<K, V> next() {
    if (changes != map.changes) throw new ConcurrentModificationException();
    if (next == null) throw new NoSuchElementException();
    last = next;
    lastKey = held;
    next = next.next;
    step();
    return last;
  }

  public void remove() {
    if (last == null) throw new IllegalStateException();
    if (changes != map.changes) throw new ConcurrentModificationException();
    map.remove(lastKey);
    changes = map.changes;
    last = null;
    lastKey = null;
  }
}
