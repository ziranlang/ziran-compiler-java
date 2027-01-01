package java.util.concurrent.atomic;

/** A flag that changes in one step. */
public class AtomicBoolean {
  private boolean value;

  public AtomicBoolean() {
  }

  public AtomicBoolean(boolean value) {
    this.value = value;
  }

  public boolean get() {
    return value;
  }

  public void set(boolean next) {
    value = next;
  }

  public void lazySet(boolean next) {
    value = next;
  }

  public boolean getAndSet(boolean next) {
    boolean old = value;
    value = next;
    return old;
  }

  public boolean compareAndSet(boolean expected, boolean next) {
    if (value != expected) return false;
    value = next;
    return true;
  }

  public String toString() {
    return String.valueOf(value);
  }
}
