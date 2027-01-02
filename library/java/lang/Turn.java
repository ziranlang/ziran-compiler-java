package java.lang;

/**
 * The state of a thread, and the order in which threads run. They take turns: one goes on, on a
 * stack of its own, until it sleeps, waits or ends. The first thread runs main and the frames of a
 * game, and gives the others their turns whenever it waits.
 */
public final class Turn {
  /** What a thread waits for. */
  public interface Ready {
    boolean is();
  }

  /** Something that runs later. */
  public interface Work {
    void go();
  }

  /** Runs work before the next frame of a game. Answers false without a game. */
  public interface Frames {
    boolean next(Work work);
  }

  private static final Turn first = new Turn(null, "main", false);
  private static Turn current = first;
  /** Threads that have started and not ended, in the order of their start. */
  private static Turn threads;

  private static Frames frames;
  private static boolean posted, posting;
  private static int unnamed, numbers, waits;
  static Thread.UncaughtExceptionHandler handler;

  Thread thread;
  String name;
  final int number;
  int priority = 5;
  boolean started, ended, daemon, interrupted, blocked;
  Thread.UncaughtExceptionHandler own;
  private Object stack;
  private Turn next;
  private Ready ready;
  private double until;
  private Object[] monitors = new Object[4];
  private int entered, waiting;
  private Object released;
  private boolean permit;
  private Object blocker;

  Turn(Thread thread, String name, boolean daemon) {
    this.thread = thread;
    this.name = name == null ? "Thread-" + unnamed++ : name;
    this.daemon = daemon;
    number = ++numbers;
  }

  private static native Object stack(Work work);

  private static native void resume(Object stack);

  private static native void leave();

  private static native void pause(double milliseconds);

  static Turn now() {
    return current;
  }

  Thread thread() {
    if (thread == null) {
      thread = new Thread(this);
    }
    return thread;
  }

  private static double time() {
    return System.nanoTime() / 1000000.0;
  }

  /** The time after MILLISECONDS, for {@link #await}; never 0, which stands for no limit. */
  public static double after(double milliseconds) {
    return time() + milliseconds;
  }

  // ---- Waiting ----

  /** Lets the other threads go on until READY, or until the time UNTIL unless it is 0. */
  public static void await(Ready ready, double until) {
    Turn self = current;
    self.ready = ready;
    self.until = until;
    if (self == first) {
      do {
        if (!turns() && !self.goesOn()) {
          idle();
        }
      } while (!self.goesOn());
    } else {
      leave();
    }
    self.ready = null;
    self.until = 0;
  }

  /**
   * Waits until READY, or until the time UNTIL unless it is 0. Answers whether it is ready. An
   * interruption ends this with an error.
   */
  public static boolean waits(Ready ready, double until) throws InterruptedException {
    if (!ready.is()) {
      Turn self = current;
      checkInterrupted(null);
      await(() -> self.interrupted || ready.is(), until);
      if (!ready.is()) {
        checkInterrupted(null);
        return false;
      }
    }
    return true;
  }

  /** Gives every other thread that can go on one turn. */
  public static void pass() {
    await(() -> true, 0);
  }

  private boolean goesOn() {
    return ready == null || ready.is() || (until != 0 && time() >= until);
  }

  /** One turn for each thread that can go on. Answers whether there was one. */
  private static boolean turns() {
    boolean any = false;
    Turn before = null;
    for (Turn turn = threads; turn != null; turn = turn.next) {
      if (turn.goesOn()) {
        any = true;
        current = turn;
        resume(turn.stack);
        current = first;
      }
      if (!turn.ended) {
        before = turn;
      } else if (before == null) {
        threads = turn.next;
      } else {
        before.next = turn.next;
      }
    }
    return any;
  }

  /** Nothing can go on before the first of the times that threads wait for. */
  private static void idle() {
    double soon = first.until;
    for (Turn turn = threads; turn != null; turn = turn.next) {
      if (turn.until != 0 && (soon == 0 || turn.until < soon)) {
        soon = turn.until;
      }
    }
    if (soon == 0) {
      throw new Error("No runnable Java thread");
    }
    pause(soon - time());
  }

  /** Whether the thread was interrupted; this forgets it. */
  public static boolean wasInterrupted() {
    boolean was = current.interrupted;
    current.interrupted = false;
    return was;
  }

  public static void checkInterrupted(String message) throws InterruptedException {
    if (wasInterrupted()) {
      throw new InterruptedException(message);
    }
  }

  static void sleep(double milliseconds) throws InterruptedException {
    checkInterrupted("sleep interrupted");
    Turn self = current;
    await(() -> self.interrupted, after(milliseconds));
    checkInterrupted("sleep interrupted");
  }

  /** Waits for the end of this thread, for MILLISECONDS unless they are 0. */
  void join(double milliseconds) throws InterruptedException {
    checkInterrupted(null);
    Turn self = current;
    if (started && !ended) {
      await(() -> ended || self.interrupted, milliseconds == 0 ? 0 : after(milliseconds));
    }
    checkInterrupted(null);
  }

  // ---- Permits ----

  /** Waits for the permit of this thread until the time UNTIL, or for ever if it is 0. */
  public static void park(Object blocker, double until) {
    Turn self = current;
    if (!self.permit && !self.interrupted) {
      self.blocker = blocker;
      await(() -> self.permit || self.interrupted, until);
      self.blocker = null;
    }
    self.permit = false;
  }

  public static void unpark(Thread thread) {
    thread.$turn.permit = true;
  }

  /** What THREAD said that it waits for. */
  public static Object blocker(Thread thread) {
    return thread.$turn.blocker;
  }

  public static void blocks(Object blocker) {
    current.blocker = blocker;
  }

  // ---- Monitors ----

  private boolean holds(Object monitor) {
    if (monitor != released) {
      for (int i = entered; i-- > 0; ) {
        if (monitors[i] == monitor) {
          return true;
        }
      }
    }
    return false;
  }

  /** Whether another thread is in MONITOR. */
  private boolean taken(Object monitor) {
    if (this != first && first.holds(monitor)) {
      return true;
    }
    for (Turn turn = threads; turn != null; turn = turn.next) {
      if (turn != this && turn.holds(monitor)) {
        return true;
      }
    }
    return false;
  }

  private void waitFor(Object monitor) {
    if (threads != null && taken(monitor)) {
      blocked = true;
      await(() -> !taken(monitor), 0);
      blocked = false;
    }
  }

  public static void enter(Object monitor) {
    if (monitor == null) {
      throw new NullPointerException();
    }
    Turn self = current;
    self.waitFor(monitor);
    if (self.entered == self.monitors.length) {
      Object[] more = new Object[self.entered * 2];
      System.arraycopy(self.monitors, 0, more, 0, self.entered);
      self.monitors = more;
    }
    self.monitors[self.entered++] = monitor;
  }

  public static void exit() {
    current.monitors[--current.entered] = null;
  }

  public static boolean owns(Object monitor) {
    if (monitor == null) {
      throw new NullPointerException();
    }
    return current.holds(monitor);
  }

  /** What Object.wait does, for MILLISECONDS unless they are 0. */
  public static void rest(Object monitor, double milliseconds) throws InterruptedException {
    if (milliseconds < 0) {
      throw new IllegalArgumentException("timeout value is negative");
    }
    checkOwner(monitor);
    checkInterrupted(null);
    Turn self = current;
    self.released = monitor;
    self.waiting = ++waits;
    await(
        () -> self.waiting == 0 || self.interrupted,
        milliseconds == 0 ? 0 : after(milliseconds));
    boolean notified = self.waiting == 0;
    self.waiting = 0;
    self.waitFor(monitor);
    self.released = null;
    if (!notified) {
      checkInterrupted(null);
    }
  }

  /** Object.notify, or notifyAll for ALL threads. The one that waits longest is the next. */
  public static void wake(Object monitor, boolean all) {
    checkOwner(monitor);
    Turn longest = first.waiting != 0 && first.released == monitor ? first : null;
    if (all && longest != null) {
      longest.waiting = 0;
    }
    for (Turn turn = threads; turn != null; turn = turn.next) {
      if (turn.waiting != 0 && turn.released == monitor) {
        if (all) {
          turn.waiting = 0;
        } else if (longest == null || turn.waiting < longest.waiting) {
          longest = turn;
        }
      }
    }
    if (longest != null) {
      longest.waiting = 0;
    }
  }

  private static void checkOwner(Object monitor) {
    if (!owns(monitor)) {
      throw new IllegalMonitorStateException("current thread is not owner");
    }
  }

  Thread.State state() {
    return !started && this != first ? Thread.State.NEW
        : ended ? Thread.State.TERMINATED
        : blocked ? Thread.State.BLOCKED
        : ready == null ? Thread.State.RUNNABLE
        : until != 0 ? Thread.State.TIMED_WAITING
        : Thread.State.WAITING;
  }

  // ---- Start and end ----

  /** Starts a daemon thread for WORK. */
  public static void begin(Work work) {
    new Turn(null, null, true).start(work);
  }

  void start(Work work) {
    if (started) {
      throw new IllegalThreadStateException();
    }
    started = true;
    stack = stack(() -> {
      try {
        work.go();
      } catch (Throwable error) {
        fails(error);
      }
      ended = true;
    });
    Turn last = threads;
    while (last != null && last.next != null) {
      last = last.next;
    }
    if (last == null) {
      threads = this;
    } else {
      last.next = this;
    }
    post();
  }

  private void fails(Throwable error) {
    try {
      thread().getUncaughtExceptionHandler().uncaughtException(thread(), error);
    } catch (Throwable ignored) {
      // As the JVM does.
    }
  }

  /** What an error that nothing catches does without a handler of the thread. */
  static void uncaught(Thread thread, Throwable error) {
    if (handler != null) {
      handler.uncaughtException(thread, error);
    } else {
      ErrorOutput.write("Exception in thread \"" + thread.getName() + "\" " + ErrorTrace.text(error));
    }
  }

  /** Whether a handler of the program took the ERROR that ended main. */
  public static boolean handles(Throwable error) {
    if (first.own == null && handler == null) {
      return false;
    }
    first.fails(error);
    return true;
  }

  /** Whether a thread has started and not ended. */
  public static boolean working() {
    return threads != null;
  }

  private static boolean waited() {
    for (Turn turn = threads; turn != null; turn = turn.next) {
      if (!turn.daemon) {
        return false;
      }
    }
    return true;
  }

  /** The end of main, after which the other threads go on, in the frames of a game if there is one. */
  public static void finish() {
    post();
    if (!posted && !waited()) {
      await(() -> waited(), 0);
    }
  }

  // ---- Games ----

  /** The threads of a game go on once in each frame, before it draws. */
  public static void follow(Frames source) {
    frames = source;
  }

  private static void post() {
    if (frames != null && !posted) {
      posted = posting = true;
      posted = frames.next(() -> frame());
      posting = false;
    }
  }

  private static void frame() {
    posted = false;
    if (!posting) { // An application that runs the work at once has no frames.
      turns();
      if (threads != null) {
        post();
      }
    }
  }
}
