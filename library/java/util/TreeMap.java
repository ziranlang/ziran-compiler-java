package java.util;

import java.util.Comparator;

/** A search tree whose two sides never differ by more than one level. */
public class TreeMap<K, V> extends AbstractTree<K, V> {
  TreeEntry<K, V> root;
  final Comparator<Object> order;
  int count;
  int changes;
  /** Whether a walk goes on while the map changes. */
  boolean shared;

  public TreeMap() {
    order = null;
  }

  public TreeMap(Comparator<K> order) {
    this.order = (Comparator<Object>) order;
  }

  public TreeMap(Map<K, V> other) {
    order = null;
    putAll(other);
  }

  public TreeMap(SortedMap<K, V> other) {
    order = (Comparator<Object>) other.comparator();
    putAll(other);
  }

  int compare(Object a, Object b) {
    return Sorting.compare(a, b, order);
  }

  public int size() {
    return count;
  }

  MapEntry<K, V> find(Object key) {
    TreeEntry<K, V> entry = root;
    if (key == null && order == null) throw new NullPointerException();
    while (entry != null) {
      int side = compare(key, entry.key);
      if (side == 0) return entry;
      entry = side < 0 ? entry.left : entry.right;
    }
    return null;
  }

  private static <A, B> int height(TreeEntry<A, B> entry) {
    return entry == null ? 0 : entry.height;
  }

  private void measure(TreeEntry<K, V> entry) {
    entry.height = Math.max(height(entry.left), height(entry.right)) + 1;
  }

  private TreeEntry<K, V> turnRight(TreeEntry<K, V> entry) {
    TreeEntry<K, V> top = entry.left;
    entry.left = top.right;
    top.right = entry;
    measure(entry);
    measure(top);
    return top;
  }

  private TreeEntry<K, V> turnLeft(TreeEntry<K, V> entry) {
    TreeEntry<K, V> top = entry.right;
    entry.right = top.left;
    top.left = entry;
    measure(entry);
    measure(top);
    return top;
  }

  private TreeEntry<K, V> balance(TreeEntry<K, V> entry) {
    measure(entry);
    int lean = height(entry.left) - height(entry.right);
    if (lean > 1) {
      if (height(entry.left.left) < height(entry.left.right)) entry.left = turnLeft(entry.left);
      return turnRight(entry);
    }
    if (lean < -1) {
      if (height(entry.right.right) < height(entry.right.left)) {
        entry.right = turnRight(entry.right);
      }
      return turnLeft(entry);
    }
    return entry;
  }

  private TreeEntry<K, V> insert(TreeEntry<K, V> at, TreeEntry<K, V> entry) {
    if (at == null) return entry;
    if (compare(entry.key, at.key) < 0) at.left = insert(at.left, entry);
    else at.right = insert(at.right, entry);
    return balance(at);
  }

  private TreeEntry<K, V> withoutFirst(TreeEntry<K, V> at) {
    if (at.left == null) return at.right;
    at.left = withoutFirst(at.left);
    return balance(at);
  }

  private TreeEntry<K, V> without(TreeEntry<K, V> at, Object key) {
    int side = compare(key, at.key);
    if (side < 0) {
      at.left = without(at.left, key);
    } else if (side > 0) {
      at.right = without(at.right, key);
    } else if (at.left == null) {
      return at.right;
    } else if (at.right == null) {
      return at.left;
    } else {
      TreeEntry<K, V> next = at.right;
      while (next.left != null) next = next.left;
      next.right = withoutFirst(at.right);
      next.left = at.left;
      return balance(next);
    }
    return balance(at);
  }

  public V put(K key, V value) {
    MapEntry<K, V> known = find(key);
    if (known != null) return known.setValue(value);
    if (root == null) compare(key, key);
    root = insert(root, new TreeEntry<K, V>(key, value));
    count++;
    changes++;
    return null;
  }

  public V remove(Object key) {
    MapEntry<K, V> known = find(key);
    if (known == null) return null;
    root = without(root, key);
    count--;
    changes++;
    return known.value;
  }

  public void clear() {
    root = null;
    count = 0;
    changes++;
  }

  TreeEntry<K, V> near(Object key, boolean before, boolean itself) {
    TreeEntry<K, V> best = null;
    TreeEntry<K, V> entry = root;
    while (entry != null) {
      int side = compare(key, entry.key);
      if (side == 0 && itself) return entry;
      if (before ? side > 0 : side < 0) {
        best = entry;
        entry = before ? entry.right : entry.left;
      } else {
        entry = before ? entry.left : entry.right;
      }
    }
    return best;
  }

  TreeEntry<K, V> end(boolean last) {
    TreeEntry<K, V> entry = root;
    while (entry != null && (last ? entry.right : entry.left) != null) {
      entry = last ? entry.right : entry.left;
    }
    return entry;
  }

  public Comparator<K> comparator() {
    return (Comparator<K>) order;
  }

  TreeView<K, V> view(boolean down, int lowBound, Object low, int highBound, Object high) {
    return new TreeView<K, V>(this, down, lowBound, low, highBound, high);
  }

  private TreeView<K, V> whole(boolean down) {
    return view(down, 0, null, 0, null);
  }

  NavigableMap<K, V> part(int fromBound, K from, int toBound, K to) {
    return whole(false).part(fromBound, from, toBound, to);
  }

  public NavigableMap<K, V> descendingMap() {
    return whole(true);
  }

  public Object clone() {
    return new TreeMap<K, V>((SortedMap<K, V>) this);
  }
}
