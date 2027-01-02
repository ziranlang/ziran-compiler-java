package java.lang.ref;

public class PhantomReference<T> extends Reference<T> {
  public PhantomReference(T value, ReferenceQueue<T> queue) {
    super(value, queue, true);
  }

  public T get() {
    return null;
  }
}
