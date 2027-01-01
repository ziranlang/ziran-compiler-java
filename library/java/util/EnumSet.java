package java.util;

/** A set in the order in which the enum declares its constants. */
public class EnumSet<E> extends TreeSet<E> {
  private final Class<E> type;

  private EnumSet(Class<E> type) {
    super();
    this.type = type;
  }

  /** A constant with a body of its own has a class below the one of the enum. */
  private static <E> Class<E> typeOf(E constant) {
    Class<E> type = (Class<E>) constant.getClass();
    return type.isEnum() ? type : (Class<E>) type.getSuperclass();
  }

  public static <E extends Enum<E>> EnumSet<E> noneOf(Class<E> type) {
    return new EnumSet<E>(type);
  }

  public static <E extends Enum<E>> EnumSet<E> allOf(Class<E> type) {
    EnumSet<E> all = new EnumSet<E>(type);
    for (E constant : type.getEnumConstants()) all.add(constant);
    return all;
  }

  public static <E extends Enum<E>> EnumSet<E> of(E first, E... rest) {
    EnumSet<E> some = new EnumSet<E>(typeOf(first));
    some.add(first);
    for (E constant : rest) some.add(constant);
    return some;
  }

  public static <E extends Enum<E>> EnumSet<E> range(E from, E to) {
    if (from.ordinal() > to.ordinal()) throw new IllegalArgumentException(from + " > " + to);
    EnumSet<E> some = new EnumSet<E>(typeOf(from));
    for (E constant : typeOf(from).getEnumConstants()) {
      if (constant.ordinal() >= from.ordinal() && constant.ordinal() <= to.ordinal()) some.add(constant);
    }
    return some;
  }

  public static <E extends Enum<E>> EnumSet<E> copyOf(Collection<E> other) {
    if (other.isEmpty() && !(other instanceof EnumSet)) {
      throw new IllegalArgumentException("Collection is empty");
    }
    Class<E> type = other instanceof EnumSet ? ((EnumSet<E>) other).type
        : typeOf(other.iterator().next());
    EnumSet<E> copy = new EnumSet<E>(type);
    copy.addAll(other);
    return copy;
  }

  public static <E extends Enum<E>> EnumSet<E> complementOf(EnumSet<E> other) {
    EnumSet<E> rest = allOf(other.type);
    rest.removeAll(other);
    return rest;
  }

  public EnumSet<E> clone() {
    EnumSet<E> copy = new EnumSet<E>(type);
    copy.addAll(this);
    return copy;
  }
}
