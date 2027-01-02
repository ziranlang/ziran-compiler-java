package java.lang.ref;

/** Goes only when memory runs out, which ends a program here. So it keeps its value. */
public class SoftReference<T> extends Reference<T> {
  public SoftReference(T value) {
    super(value, null, false);
  }

  public SoftReference(T value, ReferenceQueue<T> queue) {
    super(value, queue, false);
  }
}
