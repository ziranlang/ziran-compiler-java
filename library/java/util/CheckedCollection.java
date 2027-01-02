package java.util;

import java.util.Arrays;
import java.util.Objects;
import java.util.function.Predicate;

/** Values that refuse a value of another class than theirs at once. */
class CheckedCollection<E> extends AbstractCollection<E> {
  final Collection<E> values;
  final Class<E> type;

  CheckedCollection(Collection<E> values, Class<E> type) {
    this.values = Objects.requireNonNull(values, "c");
    this.type = Objects.requireNonNull(type, "type");
  }

  E checked(E value) {
    if (value != null && !type.isInstance(value)) {
      throw new ClassCastException(
          "Attempt to insert " + value.getClass() + " element into collection with element type " + type);
    }
    return value;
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

  public boolean add(E value) {
    return values.add(checked(value));
  }

  public boolean addAll(Collection<E> other) {
    Object[] given = other.toArray();
    for (Object value : given) checked((E) value);
    return values.addAll(Arrays.asList((E[]) given));
  }

  public boolean remove(Object value) {
    return values.remove(value);
  }

  public boolean removeAll(Collection<E> other) {
    return values.removeAll(other);
  }

  public boolean retainAll(Collection<E> other) {
    return values.retainAll(other);
  }

  public boolean removeIf(Predicate<E> test) {
    return values.removeIf(test);
  }

  public void clear() {
    values.clear();
  }

  public Iterator<E> iterator() {
    return values.iterator();
  }

  public String toString() {
    return values.toString();
  }
}
