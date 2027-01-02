package java.util;

/** Work that a Timer does once or again and again. */
public abstract class TimerTask implements Runnable {
  /** When the task runs next, in milliseconds since 1970. */
  long $next;
  /** The time between two runs: 0 for a single run, below 0 after the end of the last one. */
  long $period;
  /** 0 before a timer has it, then 1 while it waits, 2 after its only run, 3 when cancelled. */
  int $state;

  protected TimerTask() {
  }

  public abstract void run();

  public boolean cancel() {
    boolean waited = $state == 1;
    $state = 3;
    return waited;
  }

  public long scheduledExecutionTime() {
    return $period < 0 ? $next + $period : $next - $period;
  }
}
