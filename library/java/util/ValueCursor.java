package java.util;

class ValueCursor<V> implements Iterator<V> {
  final Iterator<Map.Entry<Object, V>> each;

  ValueCursor(Iterator<Map.Entry<Object, V>> each) {
    this.each = each;
  }

  public boolean hasNext() {
    return each.hasNext();
  }

  public V next() {
    return each.next().getValue();
  }

  public void remove() {
    each.remove();
  }
}
