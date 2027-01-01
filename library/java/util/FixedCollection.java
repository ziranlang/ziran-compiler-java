package java.util;

import java.util.function.Predicate;

/** Values that nobody can change through it. */
class FixedCollection<E> extends AbstractCollection<E> {
  final Collection<E> values;

  FixedCollection(Collection<E> values) {
    this.values = values;
  }

  public int size() {
    return values.size();
  }

  public boolean contains(Object value) {
    return values.contains(value);
  }

  public boolean remove(Object value) {
    throw new UnsupportedOperationException();
  }

  public boolean removeAll(Collection<E> other) {
    throw new UnsupportedOperationException();
  }

  public boolean retainAll(Collection<E> other) {
    throw new UnsupportedOperationException();
  }

  public boolean removeIf(Predicate<E> test) {
    throw new UnsupportedOperationException();
  }

  public void clear() {
    throw new UnsupportedOperationException();
  }

  public Iterator<E> iterator() {
    return new FixedCursor<E>(values.iterator());
  }

  public String toString() {
    return values.toString();
  }
}
