package java.util;

/** The functions of a map that a library keeps. */
interface LibraryStore {
  boolean has(Object key);

  Object read(Object key);

  void write(Object key, Object value);

  void drop(Object key);

  void clear();

  int size();

  Object[] names();
}
