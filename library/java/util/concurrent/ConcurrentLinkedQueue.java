package java.util.concurrent;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.SplitSource;
import java.util.Spliterator;

/** A queue that several threads fill and empty; they take turns here. */
public class ConcurrentLinkedQueue<E> extends ArrayDeque<E> implements SplitSource {
  public ConcurrentLinkedQueue() {
    super();
  }

  public ConcurrentLinkedQueue(Collection<E> other) {
    super(other);
  }

  public int $traits() {
    return Spliterator.ORDERED | Spliterator.NONNULL | Spliterator.CONCURRENT;
  }
}
