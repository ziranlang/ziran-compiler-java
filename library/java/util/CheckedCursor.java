package java.util;

class CheckedCursor<E> implements ListIterator<E> {
  final ListIterator<E> each;
  final CheckedCollection<E> owner;

  CheckedCursor(ListIterator<E> each, CheckedCollection<E> owner) {
    this.each = each;
    this.owner = owner;
  }

  public boolean hasNext() {
    return each.hasNext();
  }

  public E next() {
    return each.next();
  }

  public boolean hasPrevious() {
    return each.hasPrevious();
  }

  public E previous() {
    return each.previous();
  }

  public int nextIndex() {
    return each.nextIndex();
  }

  public int previousIndex() {
    return each.previousIndex();
  }

  public void remove() {
    each.remove();
  }

  public void set(E value) {
    each.set(owner.checked(value));
  }

  public void add(E value) {
    each.add(owner.checked(value));
  }
}
