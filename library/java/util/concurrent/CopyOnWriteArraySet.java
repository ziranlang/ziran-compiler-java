package java.util.concurrent;

import java.util.AbstractSet;
import java.util.Collection;
import java.util.Iterator;
import java.util.SplitSource;
import java.util.Spliterator;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** A set in the order of its first additions, whose iterators walk the values of their start. */
public class CopyOnWriteArraySet<E> extends AbstractSet<E> implements SplitSource {
  private final CopyOnWriteArrayList<E> values = new CopyOnWriteArrayList<E>();

  public CopyOnWriteArraySet() {}

  public CopyOnWriteArraySet(Collection<E> other) {
    values.addAllAbsent(other);
  }

  public int size() {
    return values.size();
  }

  public boolean isEmpty() {
    return values.isEmpty();
  }

  public boolean contains(Object value) {
    return values.contains(value);
  }

  public void clear() {
    values.clear();
  }

  public boolean add(E value) {
    return values.addIfAbsent(value);
  }

  public boolean remove(Object value) {
    return values.remove(value);
  }

  public boolean addAll(Collection<E> other) {
    return values.addAllAbsent(other) > 0;
  }

  public boolean removeAll(Collection<Object> other) {
    return values.removeAll(other);
  }

  public boolean retainAll(Collection<Object> other) {
    return values.retainAll(other);
  }

  public boolean removeIf(Predicate<E> test) {
    return values.removeIf(test);
  }

  public void forEach(Consumer<E> action) {
    values.forEach(action);
  }

  public Iterator<E> iterator() {
    return values.iterator();
  }

  public int $traits() {
    return Spliterator.DISTINCT | Spliterator.IMMUTABLE;
  }
}
