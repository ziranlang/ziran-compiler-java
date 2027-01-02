package java.util;

/** Runs its tasks one after the other, on a thread of its own. */
public class Timer {
  private static int count;

  private final ArrayList<TimerTask> tasks = new ArrayList<TimerTask>();
  private final Thread thread;
  private boolean ended;

  public Timer() {
    this("Timer-" + count++);
  }

  public Timer(boolean daemon) {
    this("Timer-" + count++, daemon);
  }

  public Timer(String name) {
    this(name, false);
  }

  public Timer(String name, boolean daemon) {
    if (name == null) throw new NullPointerException("name is null");
    thread = new Thread(() -> work(), name);
    thread.setDaemon(daemon);
    thread.start();
  }

  private void work() {
    try {
      while (true) {
        TimerTask task = due();
        if (task == null) return;
        task.run();
      }
    } catch (InterruptedException end) {
      // Nobody but a cancelled timer interrupts this thread.
    } finally {
      ended = true;
      tasks.clear();
    }
  }

  /** Waits for the next task, or gives null after the end of the timer. */
  private TimerTask due() throws InterruptedException {
    synchronized (tasks) {
      while (true) {
        while (tasks.isEmpty()) {
          if (ended) return null;
          tasks.wait();
        }
        if (ended) return null;
        TimerTask first = tasks.get(0);
        if (first.$state == 3) {
          tasks.remove(0);
          continue;
        }
        long now = System.currentTimeMillis();
        long time = first.$next;
        if (time > now) {
          tasks.wait(time - now);
          continue;
        }
        tasks.remove(0);
        if (first.$period == 0) {
          first.$state = 2;
        } else {
          first.$next = first.$period < 0 ? now - first.$period : time + first.$period;
          insert(first);
        }
        return first;
      }
    }
  }

  private void insert(TimerTask task) {
    int at = tasks.size();
    while (at > 0 && tasks.get(at - 1).$next > task.$next) at--;
    tasks.add(at, task);
  }

  private void plan(TimerTask task, long time, long period) {
    if (time < 0) throw new IllegalArgumentException("Illegal execution time.");
    synchronized (tasks) {
      if (ended) throw new IllegalStateException("Timer already cancelled.");
      if (task.$state != 0) {
        throw new IllegalStateException("Task already scheduled or cancelled");
      }
      task.$next = time;
      task.$period = period;
      task.$state = 1;
      insert(task);
      if (tasks.get(0) == task) tasks.notify();
    }
  }

  private static long after(long delay) {
    if (delay < 0) throw new IllegalArgumentException("Negative delay.");
    return System.currentTimeMillis() + delay;
  }

  private static long checked(long period) {
    if (period <= 0) throw new IllegalArgumentException("Non-positive period.");
    return period;
  }

  public void schedule(TimerTask task, long delay) {
    plan(task, after(delay), 0);
  }

  public void schedule(TimerTask task, Date time) {
    plan(task, time.getTime(), 0);
  }

  public void schedule(TimerTask task, long delay, long period) {
    long time = after(delay);
    plan(task, time, -checked(period));
  }

  public void schedule(TimerTask task, Date first, long period) {
    plan(task, first.getTime(), -checked(period));
  }

  public void scheduleAtFixedRate(TimerTask task, long delay, long period) {
    long time = after(delay);
    plan(task, time, checked(period));
  }

  public void scheduleAtFixedRate(TimerTask task, Date first, long period) {
    plan(task, first.getTime(), checked(period));
  }

  public void cancel() {
    synchronized (tasks) {
      tasks.clear();
      ended = true;
      tasks.notify();
    }
  }

  public int purge() {
    synchronized (tasks) {
      int before = tasks.size();
      for (int i = before - 1; i >= 0; i--) {
        if (tasks.get(i).$state == 3) tasks.remove(i);
      }
      return before - tasks.size();
    }
  }
}
