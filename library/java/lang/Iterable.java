package java.lang;

import java.util.Iterator;
import java.util.function.Consumer;

public interface Iterable<T> {
  Iterator<T> iterator();

  default void forEach(Consumer<T> action) {
    for (T item : this) {
      action.accept(item);
    }
  }
}
