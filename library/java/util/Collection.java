package java.util;

import java.util.function.Consumer;
import java.util.function.Predicate;

public interface Collection<E> extends Iterable<E> {
  Iterator<E> iterator();

  int size();

  boolean isEmpty();

  boolean contains(Object value);

  boolean add(E value);

  boolean remove(Object value);

  boolean addAll(Collection<E> other);

  boolean containsAll(Collection<E> other);

  boolean removeAll(Collection<E> other);

  boolean retainAll(Collection<E> other);

  default boolean removeIf(Predicate<E> test) {
    boolean changed = false;
    Iterator<E> each = iterator();
    while (each.hasNext()) {
      if (test.test(each.next())) {
        each.remove();
        changed = true;
      }
    }
    return changed;
  }

  default void forEach(Consumer<E> action) {
    Iterator<E> each = iterator();
    while (each.hasNext()) {
      action.accept(each.next());
    }
  }

  void clear();

  Object[] toArray();

  E[] toArray(E[] target);
}
