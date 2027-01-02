package java.lang.ref;

/** A reference that does not keep what it refers to. */
public abstract class Reference<T> {
  /* What the collector can take, or the value itself where nothing tells of its end. */
  private Object held;
  private final boolean weak;
  final ReferenceQueue<T> queue;
  boolean enqueued;

  Reference(T value, ReferenceQueue<T> queue, boolean weak) {
    this.weak = weak && weakable(value);
    held = this.weak ? weakOf(value) : value;
    this.queue = queue;
    if (queue != null) queue.watch(this);
  }

  private static native Object weakOf(Object value);

  private static native Object weakGet(Object reference);

  private static native boolean weakable(Object value);

  T value() {
    return (T) (weak && held != null ? weakGet(held) : held);
  }

  public T get() {
    return value();
  }

  public boolean refersTo(T other) {
    return value() == other;
  }

  public void clear() {
    held = null;
  }

  public boolean isEnqueued() {
    return enqueued;
  }

  public boolean enqueue() {
    clear();
    return queue != null && queue.add(this);
  }

  public static void reachabilityFence(Object value) {
  }

  /** What System.gc does: makes garbage until the collector has come. */
  public static void $collect() {
    Object mark = mark();
    Object last = null;
    for (int i = 0; i < 20000000 && (i % 1000 != 0 || weakGet(mark) != null); i++) {
      last = new Object[] {last};
      if (i % 100 == 0) last = null;
    }
  }

  private static Object mark() {
    return weakOf(new Object[1]);
  }
}
