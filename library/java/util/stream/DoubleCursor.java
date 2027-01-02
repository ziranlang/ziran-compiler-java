package java.util.stream;

import java.util.Iterator;
import java.util.PrimitiveIterator;

/** The numbers of a stream, one by one. */
class DoubleCursor implements PrimitiveIterator.OfDouble {
  private final Iterator<Double> from;

  DoubleCursor(Iterator<Double> from) {
    this.from = from;
  }

  public boolean hasNext() {
    return from.hasNext();
  }

  public double nextDouble() {
    return from.next();
  }
}
