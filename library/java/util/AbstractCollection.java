package java.util;

import java.util.function.Consumer;
import java.util.function.Predicate;

/** What the collections share. A collection only has to offer an iterator and its size. */
public abstract class AbstractCollection<E> implements Collection<E> {
  public abstract Iterator<E> iterator();

  public abstract int size();

  public boolean isEmpty() {
    return size() == 0;
  }

  public boolean contains(Object value) {
    Iterator<E> each = iterator();
    while (each.hasNext()) {
      E next = each.next();
      if (value == null ? next == null : value.equals(next)) return true;
    }
    return false;
  }

  public boolean add(E value) {
    throw new UnsupportedOperationException();
  }

  public boolean remove(Object value) {
    Iterator<E> each = iterator();
    while (each.hasNext()) {
      E next = each.next();
      if (value == null ? next == null : value.equals(next)) {
        each.remove();
        return true;
      }
    }
    return false;
  }

  public boolean addAll(Collection<E> other) {
    boolean changed = false;
    Object[] values = other.toArray();
    for (int i = 0; i < values.length; i++) {
      if (add((E) values[i])) changed = true;
    }
    return changed;
  }

  public boolean containsAll(Collection<E> other) {
    Iterator<E> each = other.iterator();
    while (each.hasNext()) {
      if (!contains(each.next())) return false;
    }
    return true;
  }

  private boolean keep(Collection<E> other, boolean kept) {
    boolean changed = false;
    Iterator<E> each = iterator();
    while (each.hasNext()) {
      if (other.contains(each.next()) != kept) {
        each.remove();
        changed = true;
      }
    }
    return changed;
  }

  public boolean removeAll(Collection<E> other) {
    return keep(other, false);
  }

  public boolean retainAll(Collection<E> other) {
    return keep(other, true);
  }

  public boolean removeIf(Predicate<E> test) {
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

  public void forEach(Consumer<E> action) {
    Iterator<E> each = iterator();
    while (each.hasNext()) {
      action.accept(each.next());
    }
  }

  public void clear() {
    Iterator<E> each = iterator();
    while (each.hasNext()) {
      each.next();
      each.remove();
    }
  }

  public Object[] toArray() {
    Object[] out = new Object[size()];
    int i = 0;
    Iterator<E> each = iterator();
    while (each.hasNext()) {
      out[i++] = each.next();
    }
    return out;
  }

  public E[] toArray(E[] target) {
    int count = size();
    E[] out = target.length < count ? (E[]) new Object[count] : target;
    int i = 0;
    Iterator<E> each = iterator();
    while (each.hasNext()) {
      out[i++] = each.next();
    }
    if (out.length > count) out[count] = null;
    return out;
  }

  public String toString() {
    StringBuilder out = new StringBuilder("[");
    Iterator<E> each = iterator();
    boolean first = true;
    while (each.hasNext()) {
      E next = each.next();
      if (!first) out.append(", ");
      first = false;
      out.append(next == this ? "(this Collection)" : String.valueOf(next));
    }
    return out.append("]").toString();
  }
}
