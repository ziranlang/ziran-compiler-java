package java.util;

class CheckedSet<E> extends CheckedCollection<E> implements Set<E> {
  CheckedSet(Set<E> set, Class<E> type) {
    super(set, type);
  }

  public boolean equals(Object other) {
    return other == this || values.equals(other);
  }

  public int hashCode() {
    return values.hashCode();
  }
}
