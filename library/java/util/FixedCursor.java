package java.util;

class FixedCursor<E> implements Iterator<E> {
  final Iterator<E> each;

  FixedCursor(Iterator<E> each) {
    this.each = each;
  }

  public boolean hasNext() {
    return each.hasNext();
  }

  public E next() {
    return each.next();
  }

  public void remove() {
    throw new UnsupportedOperationException();
  }
}
