package java.util;

public abstract class AbstractSet<E> extends AbstractCollection<E> implements Set<E> {
  public boolean removeAll(Collection<E> other) {
    if (size() <= other.size()) return super.removeAll(other);
    boolean changed = false;
    Iterator<E> each = other.iterator();
    while (each.hasNext()) {
      if (remove(each.next())) changed = true;
    }
    return changed;
  }

  public boolean equals(Object other) {
    if (other == this) return true;
    if (!(other instanceof Set)) return false;
    Set<E> set = (Set<E>) other;
    return set.size() == size() && containsAll(set);
  }

  public int hashCode() {
    int hash = 0;
    Iterator<E> each = iterator();
    while (each.hasNext()) {
      E next = each.next();
      if (next != null) hash += next.hashCode();
    }
    return hash;
  }
}
