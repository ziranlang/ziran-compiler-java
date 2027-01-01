package java.lang;

/** Every enum constant, of the program or of a library. */
public interface Enum<E> extends Comparable<E> {
  String name();

  int ordinal();

  static <T extends Enum<T>> T valueOf(Class<T> type, String name) {
    for (T constant : type.getEnumConstants()) {
      String own = constant.name();
      if (own.equals(name)) {
        return constant;
      }
    }
    if (name == null) {
      throw new NullPointerException("Name is null");
    }
    throw new IllegalArgumentException("No enum constant " + type.getCanonicalName() + "." + name);
  }
}
