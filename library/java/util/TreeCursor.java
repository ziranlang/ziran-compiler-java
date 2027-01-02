package java.util;

import java.util.ConcurrentModificationException;
import java.util.NoSuchElementException;

class TreeCursor<K, V> implements Iterator<Map.Entry<K, V>> {
  final AbstractTree<K, V> map;
  final TreeMap<K, V> tree;
  TreeEntry<K, V> next;
  TreeEntry<K, V> last;
  int changes;

  TreeCursor(AbstractTree<K, V> map) {
    this.map = map;
    tree = map instanceof TreeView ? ((TreeView<K, V>) map).tree : (TreeMap<K, V>) map;
    next = map.end(false);
    changes = tree.changes;
  }

  public boolean hasNext() {
    return next != null;
  }

  public Map.Entry<K, V> next() {
    if (next == null) throw new NoSuchElementException();
    if (changes != tree.changes && !tree.shared) throw new ConcurrentModificationException();
    last = next;
    next = map.near(last.key, false, false);
    return last;
  }

  public void remove() {
    if (last == null) throw new IllegalStateException();
    if (changes != tree.changes && !tree.shared) throw new ConcurrentModificationException();
    tree.remove(last.key);
    changes = tree.changes;
    last = null;
  }
}
