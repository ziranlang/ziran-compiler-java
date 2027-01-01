package java.util;

/** A set that nobody can change through it. */
class FixedSet<E> extends FixedCollection<E> implements Set<E> {
  FixedSet(Set<E> set) {
    super(set);
  }

  public boolean equals(Object other) {
    return other == this || values.equals(other);
  }

  public int hashCode() {
    return values.hashCode();
  }
}
