package java.util.concurrent.atomic;

/** A reference with a number beside it, which change together. */
public class AtomicStampedReference<V> {
  private V reference;
  private int stamp;

  public AtomicStampedReference(V reference, int stamp) {
    this.reference = reference;
    this.stamp = stamp;
  }

  public V getReference() {
    return reference;
  }

  public int getStamp() {
    return stamp;
  }

  public V get(int[] holder) {
    holder[0] = stamp;
    return reference;
  }

  public boolean compareAndSet(V expected, V next, int expectedStamp, int nextStamp) {
    if (reference != expected || stamp != expectedStamp) return false;
    set(next, nextStamp);
    return true;
  }

  public boolean weakCompareAndSet(V expected, V next, int expectedStamp, int nextStamp) {
    return compareAndSet(expected, next, expectedStamp, nextStamp);
  }

  public void set(V next, int nextStamp) {
    reference = next;
    stamp = nextStamp;
  }

  public boolean attemptStamp(V expected, int nextStamp) {
    if (reference != expected) return false;
    stamp = nextStamp;
    return true;
  }
}
