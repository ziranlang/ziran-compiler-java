package java.util.stream;

import java.util.Iterator;
import java.util.PrimitiveIterator;

/** The numbers of a stream, one by one. */
class IntCursor implements PrimitiveIterator.OfInt {
  private final Iterator<Integer> from;

  IntCursor(Iterator<Integer> from) {
    this.from = from;
  }

  public boolean hasNext() {
    return from.hasNext();
  }

  public int nextInt() {
    return from.next();
  }
}
