package java.lang;

/** What still runs when the program ends: its shutdown hooks, and then the files that go. */
public final class Ending {
  public interface Work {
    void go();
  }

  private static Work hooks, files;
  private static boolean running;

  private Ending() {}

  private static native void exit(int status);

  public static void setHooks(Work work) {
    hooks = work;
  }

  public static void setFiles(Work work) {
    files = work;
  }

  public static boolean isRunning() {
    return running;
  }

  public static void run() {
    if (running) return;
    running = true;
    if (hooks != null) hooks.go();
    if (files != null) files.go();
  }

  /** Ends the program with STATUS. */
  public static void leave(int status) {
    run();
    exit(status);
  }

  /** Ends it without anything else. */
  static void halt(int status) {
    exit(status);
  }
}
