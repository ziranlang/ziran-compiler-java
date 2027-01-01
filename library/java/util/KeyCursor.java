package java.util;

class KeyCursor<E> implements Iterator<E> {
  final Iterator<Map.Entry<E, Object>> each;

  KeyCursor(Iterator<Map.Entry<E, Object>> each) {
    this.each = each;
  }

  public boolean hasNext() {
    return each.hasNext();
  }

  public E next() {
    return each.next().getKey();
  }

  public void remove() {
    each.remove();
  }
}
