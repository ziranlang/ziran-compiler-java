package java.util.concurrent.atomic;

/** One boolean. Threads take turns, so every step is one piece. */
public class AtomicBoolean {
  private boolean value;

  public AtomicBoolean() {
  }

  public AtomicBoolean(boolean first) {
    value = first;
  }

  public final boolean get() {
    return value;
  }

  public final void set(boolean next) {
    value = next;
  }

  public final boolean getAndSet(boolean next) {
    boolean old = value;
    value = next;
    return old;
  }

  public final boolean compareAndSet(boolean expected, boolean next) {
    if (value != expected) return false;
    value = next;
    return true;
  }

  public final boolean compareAndExchange(boolean expected, boolean next) {
    boolean old = value;
    if (old == expected) value = next;
    return old;
  }

  public final boolean getPlain() {
    return get();
  }

  public final boolean getOpaque() {
    return get();
  }

  public final boolean getAcquire() {
    return get();
  }

  public final void lazySet(boolean next) {
    set(next);
  }

  public final void setPlain(boolean next) {
    set(next);
  }

  public final void setOpaque(boolean next) {
    set(next);
  }

  public final void setRelease(boolean next) {
    set(next);
  }

  public final boolean weakCompareAndSet(boolean expected, boolean next) {
    return compareAndSet(expected, next);
  }

  public final boolean weakCompareAndSetPlain(boolean expected, boolean next) {
    return compareAndSet(expected, next);
  }

  public final boolean weakCompareAndSetVolatile(boolean expected, boolean next) {
    return compareAndSet(expected, next);
  }

  public final boolean weakCompareAndSetAcquire(boolean expected, boolean next) {
    return compareAndSet(expected, next);
  }

  public final boolean weakCompareAndSetRelease(boolean expected, boolean next) {
    return compareAndSet(expected, next);
  }

  public final boolean compareAndExchangeAcquire(boolean expected, boolean next) {
    return compareAndExchange(expected, next);
  }

  public final boolean compareAndExchangeRelease(boolean expected, boolean next) {
    return compareAndExchange(expected, next);
  }

  public String toString() {
    return String.valueOf(value);
  }
}
