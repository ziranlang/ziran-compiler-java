package java.util.concurrent;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.SplitSource;
import java.util.Spliterator;

/** A queue with two ends for several threads; they take turns here. */
public class ConcurrentLinkedDeque<E> extends ArrayDeque<E> implements SplitSource {
  public ConcurrentLinkedDeque() {
    super();
  }

  public ConcurrentLinkedDeque(Collection<E> other) {
    super(other);
  }

  public int $traits() {
    return Spliterator.ORDERED | Spliterator.NONNULL | Spliterator.CONCURRENT;
  }
}
