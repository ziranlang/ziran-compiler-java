package java.util;

public interface SequencedCollection<E> extends Collection<E> {
  SequencedCollection<E> reversed();

  default void addFirst(E value) {
    throw new UnsupportedOperationException();
  }

  default void addLast(E value) {
    throw new UnsupportedOperationException();
  }

  default E getFirst() {
    return iterator().next();
  }

  default E getLast() {
    return reversed().iterator().next();
  }

  default E removeFirst() {
    Iterator<E> each = iterator();
    E value = each.next();
    each.remove();
    return value;
  }

  default E removeLast() {
    return reversed().removeFirst();
  }
}
