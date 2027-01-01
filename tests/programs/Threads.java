import java.util.ArrayList;
/** Threads take turns: states, wait and notify, handlers, and a thread class with its own fields. */
public class Threads {
  static class Worker extends Thread {
    String name = "own";
    Worker(String n) { super(n); }
    void nap() throws InterruptedException { Thread.sleep(3); }
    @Override public void run() {
      for (int i = 0; i < 2; i++) {
        System.out.println(getName() + " " + name + i);
        try { nap(); } catch (InterruptedException e) { System.out.println("stop"); }
      }
    }
  }
  static final Object lock = new Object();
  static boolean full;
  static int value;
  static void put(int v) throws InterruptedException {
    synchronized (lock) { while (full) lock.wait(); value = v; full = true; lock.notifyAll(); }
  }
  static int take() throws InterruptedException {
    synchronized (lock) { while (!full) lock.wait(1000); full = false; lock.notifyAll(); return value; }
  }
  public static void main(String[] args) throws Exception {
    Worker w = new Worker("w1");
    System.out.println(w.getState());
    w.start();
    w.join();
    System.out.println(w.getState() + " " + w.isAlive() + " " + w.name);
    Thread p = new Thread(() -> { try { for (int i = 0; i < 4; i++) put(i * i); } catch (InterruptedException e) {} });
    p.start();
    for (int i = 0; i < 4; i++) System.out.println(take());
    Thread bad = new Thread("bad") { public void run() { throw new IllegalStateException("oh"); } };
    bad.setUncaughtExceptionHandler((t, e) -> System.out.println(t.getName() + " -> " + e));
    bad.start(); bad.join();
    Thread t = new Thread(new Runnable() { public void run() { System.out.println("run " + Thread.currentThread().getName()); } }, "r");
    t.start();
    t.join();
    synchronized (lock) { try { lock.wait(20); } catch (Exception e) {} }
    System.out.println(Thread.currentThread().getName() + " " + Thread.holdsLock(lock));
    Thread late = new Thread(() -> System.out.println("late"));
    late.start();
    late.join();
    Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
      public void uncaughtException(Thread x, Throwable e) { System.out.println("default " + x.getName() + " " + e.getMessage()); }
    });
    throw new RuntimeException("end");
  }
}
