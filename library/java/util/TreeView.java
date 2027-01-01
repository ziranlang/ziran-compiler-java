package java.util;

import java.util.Comparator;

/** The entries of a TreeMap between two keys, in its order or against it. */
class TreeView<K, V> extends AbstractTree<K, V> {
  final TreeMap<K, V> tree;
  final boolean down;
  final int lowBound;
  final Object low;
  final int highBound;
  final Object high;

  TreeView(
      TreeMap<K, V> tree, boolean down, int lowBound, Object low, int highBound, Object high) {
    this.tree = tree;
    this.down = down;
    this.lowBound = lowBound;
    this.low = low;
    this.highBound = highBound;
    this.high = high;
  }

  private boolean below(Object key) {
    if (lowBound == 0) return false;
    int side = tree.compare(key, low);
    return side < 0 || (side == 0 && lowBound == 2);
  }

  private boolean above(Object key) {
    if (highBound == 0) return false;
    int side = tree.compare(key, high);
    return side > 0 || (side == 0 && highBound == 2);
  }

  private boolean outside(Object key) {
    return below(key) || above(key);
  }

  /** The smallest or the largest entry, whatever the direction of this view. */
  private TreeEntry<K, V> edge(boolean largest) {
    TreeEntry<K, V> entry;
    if (largest) entry = highBound == 0 ? tree.end(true) : tree.near(high, true, highBound == 1);
    else entry = lowBound == 0 ? tree.end(false) : tree.near(low, false, lowBound == 1);
    return entry == null || outside(entry.key) ? null : entry;
  }

  TreeEntry<K, V> end(boolean last) {
    return edge(last != down);
  }

  TreeEntry<K, V> near(Object key, boolean before, boolean itself) {
    boolean smaller = before != down;
    TreeEntry<K, V> entry = tree.near(key, smaller, itself);
    if (entry == null || (smaller ? below(entry.key) : above(entry.key))) return null;
    return outside(entry.key) ? edge(smaller) : entry;
  }

  MapEntry<K, V> find(Object key) {
    return outside(key) ? null : tree.find(key);
  }

  public Comparator<K> comparator() {
    return down ? Sorting.reverse(tree.order) : tree.comparator();
  }

  public int size() {
    if (lowBound == 0 && highBound == 0) return tree.size();
    int size = 0;
    Iterator<Map.Entry<K, V>> each = entries();
    while (each.hasNext()) {
      each.next();
      size++;
    }
    return size;
  }

  public boolean isEmpty() {
    return edge(false) == null;
  }

  public V put(K key, V value) {
    if (outside(key)) throw new IllegalArgumentException("key out of range");
    return tree.put(key, value);
  }

  public V remove(Object key) {
    return outside(key) ? null : tree.remove(key);
  }

  public void clear() {
    TreeEntry<K, V> entry = edge(false);
    while (entry != null) {
      tree.remove(entry.key);
      entry = edge(false);
    }
  }

  /** A bound that leaves out its key may lie on one that does too. */
  private void check(int bound, Object key, String name) {
    if (bound == 0) return;
    boolean wrong = lowBound != 0 && tree.compare(key, low) < (lowBound == 2 && bound == 1 ? 1 : 0);
    if (highBound != 0 && tree.compare(key, high) > (highBound == 2 && bound == 1 ? -1 : 0)) {
      wrong = true;
    }
    if (wrong) throw new IllegalArgumentException(name + " out of range");
  }

  NavigableMap<K, V> part(int fromBound, K from, int toBound, K to) {
    check(fromBound, from, "fromKey");
    check(toBound, to, "toKey");
    int first = down ? toBound : fromBound;
    Object smallest = down ? to : from;
    int last = down ? fromBound : toBound;
    Object largest = down ? from : to;
    if (first != 0 && last != 0 && tree.compare(smallest, largest) > 0) {
      throw new IllegalArgumentException("fromKey > toKey");
    }
    return new TreeView<K, V>(
        tree,
        down,
        first == 0 ? lowBound : first,
        first == 0 ? low : smallest,
        last == 0 ? highBound : last,
        last == 0 ? high : largest);
  }

  public NavigableMap<K, V> descendingMap() {
    return new TreeView<K, V>(tree, !down, lowBound, low, highBound, high);
  }
}
