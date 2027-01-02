package java.lang.ref;

import java.util.ArrayList;
import java.util.concurrent.ThreadFactory;

/** Runs an action when its object is gone, or earlier when the program says so. */
public final class Cleaner {
  public interface Cleanable {
    void clean();
  }

  private static final class Watched extends PhantomReference<Object> implements Cleanable {
    private final Cleaner cleaner;
    private Runnable action;

    Watched(Object value, Cleaner cleaner, Runnable action) {
      super(value, null);
      this.cleaner = cleaner;
      this.action = action;
    }

    public void clean() {
      Runnable first = action;
      action = null;
      cleaner.watched.remove(this);
      clear();
      if (first != null) first.run();
    }
  }

  private final ArrayList<Watched> watched = new ArrayList<Watched>();
  private final ThreadFactory factory;
  private Thread thread;

  private Cleaner(ThreadFactory factory) {
    this.factory = factory;
  }

  public static Cleaner create() {
    return new Cleaner(null);
  }

  public static Cleaner create(ThreadFactory factory) {
    if (factory == null) throw new NullPointerException("threadFactory");
    return new Cleaner(factory);
  }

  public Cleanable register(Object value, Runnable action) {
    if (value == null) throw new NullPointerException("obj");
    if (action == null) throw new NullPointerException("action");
    Watched made = new Watched(value, this, action);
    watched.add(made);
    if (thread == null) {
      thread = factory == null ? new Thread(() -> work(), "Cleaner-0") : factory.newThread(() -> work());
      thread.setDaemon(true);
      thread.start();
    }
    return made;
  }

  private void work() {
    try {
      while (true) {
        Thread.sleep(50);
        for (int i = watched.size() - 1; i >= 0; i--) {
          Watched each = watched.get(i);
          if (each.value() == null) each.clean();
        }
      }
    } catch (InterruptedException end) {
      // The program ends.
    }
  }
}
