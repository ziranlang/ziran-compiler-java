package java.util.stream;

import java.util.Iterator;
import java.util.NoSuchElementException;

/** An iterator that has to look for its next value. */
abstract class Ahead<T> implements Iterator<T> {
  T value;
  private boolean found;
  private boolean done;

  /** Puts the next value into VALUE, or returns false at the end. */
  abstract boolean advance();

  public boolean hasNext() {
    if (!found && !done) {
      found = advance();
      done = !found;
    }
    return found;
  }

  public T next() {
    if (!hasNext()) throw new NoSuchElementException();
    found = false;
    return value;
  }
}
