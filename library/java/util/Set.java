package java.util;

public interface Set<E> extends Collection<E> {
  static <T> Set<T> of(T... values) {
    LinkedHashSet<T> out = new LinkedHashSet<T>();
    for (int i = 0; i < values.length; i++) {
      if (values[i] == null) throw new NullPointerException();
      if (!out.add(values[i])) {
        throw new IllegalArgumentException("duplicate element: " + values[i]);
      }
    }
    return new FixedSet<T>(out);
  }

  static <T> Set<T> copyOf(Collection<T> other) {
    return new FixedSet<T>(new LinkedHashSet<T>(other));
  }
}
