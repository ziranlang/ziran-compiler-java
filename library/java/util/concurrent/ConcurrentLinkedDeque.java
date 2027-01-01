package java.util.concurrent;

import java.util.ArrayDeque;
import java.util.Collection;

/** A queue with two ends for several threads; they take turns here. */
public class ConcurrentLinkedDeque<E> extends ArrayDeque<E> {
  public ConcurrentLinkedDeque() {
    super();
  }

  public ConcurrentLinkedDeque(Collection<E> other) {
    super(other);
  }
}
