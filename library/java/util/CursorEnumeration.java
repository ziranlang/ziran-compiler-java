package java.util;

class CursorEnumeration<E> implements Enumeration<E> {
  final Iterator<E> each;

  CursorEnumeration(Iterator<E> each) {
    this.each = each;
  }

  public boolean hasMoreElements() {
    return each.hasNext();
  }

  public E nextElement() {
    return each.next();
  }
}
