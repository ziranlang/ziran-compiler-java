package java.util.concurrent.atomic;

/** A reference with a mark beside it, which change together. */
public class AtomicMarkableReference<V> {
  private V reference;
  private boolean mark;

  public AtomicMarkableReference(V reference, boolean mark) {
    this.reference = reference;
    this.mark = mark;
  }

  public V getReference() {
    return reference;
  }

  public boolean isMarked() {
    return mark;
  }

  public V get(boolean[] holder) {
    holder[0] = mark;
    return reference;
  }

  public boolean compareAndSet(V expected, V next, boolean expectedMark, boolean nextMark) {
    if (reference != expected || mark != expectedMark) return false;
    set(next, nextMark);
    return true;
  }

  public boolean weakCompareAndSet(V expected, V next, boolean expectedMark, boolean nextMark) {
    return compareAndSet(expected, next, expectedMark, nextMark);
  }

  public void set(V next, boolean nextMark) {
    reference = next;
    mark = nextMark;
  }

  public boolean attemptMark(V expected, boolean nextMark) {
    if (reference != expected) return false;
    mark = nextMark;
    return true;
  }
}
