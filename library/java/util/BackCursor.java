package java.util;

class BackCursor<E> implements Iterator<E> {
  final ListIterator<E> each;

  BackCursor(ListIterator<E> each) {
    this.each = each;
  }

  public boolean hasNext() {
    return each.hasPrevious();
  }

  public E next() {
    return each.previous();
  }

  public void remove() {
    each.remove();
  }
}
