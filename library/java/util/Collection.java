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

  boolean removeIf(Predicate<E> test);

  void forEach(Consumer<E> action);

  void clear();

  Object[] toArray();

  E[] toArray(E[] target);
}
