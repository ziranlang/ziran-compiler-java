package java.util;

class EnumerationCursor<E> implements Iterator<E> {
  final Enumeration<E> each;

  EnumerationCursor(Enumeration<E> each) {
    this.each = each;
  }

  public boolean hasNext() {
    return each.hasMoreElements();
  }

  public E next() {
    return each.nextElement();
  }
}
