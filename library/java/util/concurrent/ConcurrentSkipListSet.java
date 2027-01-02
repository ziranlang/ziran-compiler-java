package java.util.concurrent;

import java.util.Collection;
import java.util.Comparator;
import java.util.ConcurrentTreeSet;
import java.util.SortedSet;

/** A sorted set that several threads can change. */
public class ConcurrentSkipListSet<E> extends ConcurrentTreeSet<E> {
  public ConcurrentSkipListSet() {
    super(new ConcurrentSkipListMap<E, Object>());
  }

  public ConcurrentSkipListSet(Comparator<E> order) {
    super(new ConcurrentSkipListMap<E, Object>(order));
  }

  public ConcurrentSkipListSet(Collection<E> other) {
    super(new ConcurrentSkipListMap<E, Object>());
    addAll(other);
  }

  public ConcurrentSkipListSet(SortedSet<E> other) {
    super(new ConcurrentSkipListMap<E, Object>(other.comparator()));
    addAll(other);
  }

  public ConcurrentSkipListSet<E> clone() {
    return new ConcurrentSkipListSet<E>((SortedSet<E>) this);
  }
}
