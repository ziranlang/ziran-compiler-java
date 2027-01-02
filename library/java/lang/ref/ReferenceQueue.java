package java.lang.ref;

import java.util.ArrayList;

/** The references whose values are gone. It looks for them when a program asks. */
public class ReferenceQueue<T> {
  private final ArrayList<Reference<T>> watched = new ArrayList<Reference<T>>();
  private final ArrayList<Reference<T>> gone = new ArrayList<Reference<T>>();

  public ReferenceQueue() {
  }

  void watch(Reference<T> reference) {
    watched.add(reference);
  }

  boolean add(Reference<T> reference) {
    if (reference.enqueued || !watched.contains(reference)) return false;
    watched.remove(reference);
    reference.enqueued = true;
    synchronized (gone) {
      gone.add(reference);
      gone.notifyAll();
    }
    return true;
  }

  private void look() {
    for (int i = watched.size() - 1; i >= 0; i--) {
      Reference<T> reference = watched.get(i);
      if (reference.value() == null) add(reference);
    }
  }

  public Reference<T> poll() {
    if (gone.isEmpty()) look();
    if (gone.isEmpty()) return null;
    Reference<T> first = gone.remove(0);
    first.enqueued = false;
    return first;
  }

  public Reference<T> remove(long timeout) throws InterruptedException {
    if (timeout < 0) throw new IllegalArgumentException("Negative timeout value");
    long end = System.currentTimeMillis() + timeout;
    synchronized (gone) {
      while (true) {
        Reference<T> found = poll();
        if (found != null) return found;
        long rest = timeout == 0 ? 50 : end - System.currentTimeMillis();
        if (rest <= 0) return null;
        gone.wait(Math.min(rest, 50));
      }
    }
  }

  public Reference<T> remove() throws InterruptedException {
    return remove(0);
  }
}
