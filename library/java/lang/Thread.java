package java.lang;

/** A thread of the program. See {@link Turn} for the order in which threads run. */
public class Thread implements Runnable {
  public static final int MIN_PRIORITY = 1, NORM_PRIORITY = 5, MAX_PRIORITY = 10;

  public enum State {
    NEW,
    RUNNABLE,
    BLOCKED,
    WAITING,
    TIMED_WAITING,
    TERMINATED
  }

  public interface UncaughtExceptionHandler {
    void uncaughtException(Thread thread, Throwable error);
  }

  /* One field with a name that no subclass has. */
  final Turn $turn;
  final Runnable $task;

  Thread(Turn turn) {
    $turn = turn;
    $task = null;
  }

  public Thread() {
    this((Runnable) null, null);
  }

  public Thread(Runnable task) {
    this(task, null);
  }

  public Thread(String name) {
    this((Runnable) null, name);
  }

  public Thread(Runnable task, String name) {
    $task = task;
    $turn = new Turn(this, name, Turn.now().daemon);
  }

  public static Thread currentThread() {
    return Turn.now().thread();
  }

  public static void sleep(long milliseconds) throws InterruptedException {
    sleep(milliseconds, 0);
  }

  public static void sleep(long milliseconds, int nanoseconds) throws InterruptedException {
    $check(milliseconds, nanoseconds);
    Turn.sleep(milliseconds + nanoseconds / 1000000.0);
  }

  public static void yield() {
    Turn.pass();
  }

  public static void onSpinWait() {
    Turn.pass();
  }

  public static boolean interrupted() {
    return Turn.wasInterrupted();
  }

  public static boolean holdsLock(Object monitor) {
    return Turn.owns(monitor);
  }

  public static UncaughtExceptionHandler getDefaultUncaughtExceptionHandler() {
    return Turn.handler;
  }

  public static void setDefaultUncaughtExceptionHandler(UncaughtExceptionHandler handler) {
    Turn.handler = handler;
  }

  public void start() {
    $turn.start(() -> run());
  }

  @Override
  public void run() {
    if ($task != null) {
      $task.run();
    }
  }

  private static void $check(long milliseconds, int nanoseconds) {
    if (milliseconds < 0) {
      throw new IllegalArgumentException("timeout value is negative");
    }
    if (nanoseconds < 0 || nanoseconds > 999999) {
      throw new IllegalArgumentException("nanosecond timeout value out of range");
    }
  }

  public final void join() throws InterruptedException {
    join(0);
  }

  public final void join(long milliseconds) throws InterruptedException {
    join(milliseconds, 0);
  }

  public final void join(long milliseconds, int nanoseconds) throws InterruptedException {
    $check(milliseconds, nanoseconds);
    $turn.join(milliseconds + nanoseconds / 1000000.0);
  }

  public void interrupt() {
    $turn.interrupted = $turn.started && !$turn.ended || this == currentThread();
  }

  public boolean isInterrupted() {
    return $turn.interrupted;
  }

  public final boolean isAlive() {
    return !$turn.ended && ($turn.started || this == currentThread());
  }

  public final boolean isDaemon() {
    return $turn.daemon;
  }

  public final void setDaemon(boolean daemon) {
    if (isAlive()) {
      throw new IllegalThreadStateException();
    }
    $turn.daemon = daemon;
  }

  public final String getName() {
    return $turn.name;
  }

  public final void setName(String name) {
    if (name == null) {
      throw new NullPointerException("name cannot be null");
    }
    $turn.name = name;
  }

  public final int getPriority() {
    return $turn.priority;
  }

  public final void setPriority(int priority) {
    if (priority < MIN_PRIORITY || priority > MAX_PRIORITY) {
      throw new IllegalArgumentException();
    }
    $turn.priority = priority;
  }

  public long getId() {
    return $turn.number;
  }

  public final long threadId() {
    return $turn.number;
  }

  public State getState() {
    return $turn.state();
  }

  public UncaughtExceptionHandler getUncaughtExceptionHandler() {
    if ($turn.own != null) {
      return $turn.own;
    }
    return (thread, error) -> Turn.uncaught(thread, error);
  }

  public void setUncaughtExceptionHandler(UncaughtExceptionHandler handler) {
    $turn.own = handler;
  }

  @Override
  public String toString() {
    return "Thread[#" + $turn.number + "," + $turn.name + "," + $turn.priority + ",main]";
  }
}
