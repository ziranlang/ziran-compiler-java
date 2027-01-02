package java.lang.ref;

public class WeakReference<T> extends Reference<T> {
  public WeakReference(T value) {
    super(value, null, true);
  }

  public WeakReference(T value, ReferenceQueue<T> queue) {
    super(value, queue, true);
  }
}
