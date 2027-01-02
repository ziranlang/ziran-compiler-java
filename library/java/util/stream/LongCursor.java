package java.util.stream;

import java.util.Iterator;
import java.util.PrimitiveIterator;

/** The numbers of a stream, one by one. */
class LongCursor implements PrimitiveIterator.OfLong {
  private final Iterator<Long> from;

  LongCursor(Iterator<Long> from) {
    this.from = from;
  }

  public boolean hasNext() {
    return from.hasNext();
  }

  public long nextLong() {
    return from.next();
  }
}
