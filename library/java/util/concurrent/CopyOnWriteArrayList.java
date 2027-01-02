package java.util.concurrent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.SplitSource;
import java.util.Spliterator;

/** A list whose iterators keep walking the values that it had at their start. */
public class CopyOnWriteArrayList<E> extends ArrayList<E> implements SplitSource {
  public CopyOnWriteArrayList() {
    super();
  }

  public CopyOnWriteArrayList(Collection<E> other) {
    super(other);
  }

  public CopyOnWriteArrayList(E[] values) {
    super();
    for (E value : values) add(value);
  }

  public boolean addIfAbsent(E value) {
    return !contains(value) && add(value);
  }

  /** The values for which TEST answers WANTED stay. */
  private boolean keep(Predicate<Object> test, boolean wanted) {
    ArrayList<E> kept = new ArrayList<E>();
    for (int i = 0; i < size(); i++) {
      if (test.test(get(i)) == wanted) kept.add(get(i));
    }
    if (kept.size() == size()) return false;
    clear();
    addAll(kept);
    return true;
  }

  public boolean removeIf(Predicate<E> test) {
    return keep((Predicate<Object>) test, false);
  }

  public boolean removeAll(Collection<E> other) {
    return keep(value -> other.contains(value), false);
  }

  public boolean retainAll(Collection<E> other) {
    return keep(value -> other.contains(value), true);
  }

  public int addAllAbsent(Collection<E> other) {
    int added = 0;
    for (E value : other) {
      if (addIfAbsent(value)) added++;
    }
    return added;
  }

  public int indexOf(E value, int from) {
    for (int i = from; i < size(); i++) {
      if (Objects.equals(value, get(i))) return i;
    }
    return -1;
  }

  public int lastIndexOf(E value, int from) {
    for (int i = from; i >= 0; i--) {
      if (Objects.equals(value, get(i))) return i;
    }
    return -1;
  }

  public Iterator<E> iterator() {
    Object[] now = toArray();
    return new Iterator<E>() {
      private int at;

      public boolean hasNext() {
        return at < now.length;
      }

      public E next() {
        if (at >= now.length) throw new java.util.NoSuchElementException();
        return (E) now[at++];
      }
    };
  }

  public int $traits() {
    return Spliterator.ORDERED | Spliterator.IMMUTABLE;
  }
}
