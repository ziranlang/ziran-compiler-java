package java.lang;

import java.lang.ref.Reference;
import java.util.ArrayList;

/** The machine that runs the program. Its threads take turns, so they have one processor. */
public class Runtime {
  private static final Runtime only = new Runtime();

  private Runtime() {}

  private static native double heap();

  public static Runtime getRuntime() {
    return only;
  }

  public int availableProcessors() {
    return 1;
  }

  /** The heap grows in steps of this size with what the program uses. */
  private static final double STEP = 16 * 1024 * 1024;

  public long totalMemory() {
    return (long) ((Math.floor(heap() / STEP) + 1) * STEP);
  }

  public long freeMemory() {
    return totalMemory() - (long) heap();
  }

  public long maxMemory() {
    return Math.max(totalMemory(), 4294967296L);
  }

  public void gc() {
    Reference.$collect();
  }

  public void runFinalization() {}

  public void exit(int status) {
    System.exit(status);
  }

  public void halt(int status) {
    Ending.halt(status);
  }

  private final ArrayList<Thread> hooks = new ArrayList<Thread>();

  public void addShutdownHook(Thread hook) {
    if (Ending.isRunning()) throw new IllegalStateException("Shutdown in progress");
    if (hooks.contains(hook)) throw new IllegalArgumentException("Hook previously registered");
    if (hook.isAlive()) throw new IllegalArgumentException("Hook already running");
    hooks.add(hook);
    Ending.setHooks(() -> runHooks());
  }

  public boolean removeShutdownHook(Thread hook) {
    if (Ending.isRunning()) throw new IllegalStateException("Shutdown in progress");
    if (hook == null) throw new NullPointerException();
    return hooks.remove(hook);
  }

  private void runHooks() {
    for (Thread hook : hooks) hook.start();
    for (Thread hook : hooks) {
      try {
        hook.join();
      } catch (InterruptedException again) {
        // The next one waits also.
      }
    }
  }
}
