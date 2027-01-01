package java.lang;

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

  public void gc() {}

  public void exit(int status) {
    System.exit(status);
  }

  public void halt(int status) {
    System.exit(status);
  }
}
