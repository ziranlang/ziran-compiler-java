/** Thread.sleep rests the program, and other threads go on meanwhile. */
public class Sleeps {
  static final StringBuilder log = new StringBuilder();

  static boolean near(long from, long wanted) {
    long passed = System.currentTimeMillis() - from;
    return passed >= wanted - 1 && passed < wanted + 400;
  }

  static Thread sleeper(String name, int milliseconds) {
    return new Thread(() -> {
      try {
        Thread.sleep(milliseconds);
        synchronized (log) {
          log.append(name);
        }
        Thread.sleep(milliseconds);
        synchronized (log) {
          log.append(name.toUpperCase());
        }
      } catch (InterruptedException e) {
        synchronized (log) {
          log.append("!");
        }
      }
    });
  }

  public static void main(String[] args) throws Exception {
    long start = System.currentTimeMillis();
    Thread.sleep(0);
    Thread.sleep(120);
    System.out.println("alone " + near(start, 120));
    start = System.nanoTime();
    Thread.sleep(1, 500000);
    System.out.println("nanoseconds " + (System.nanoTime() - start >= 1500000));

    Thread slow = sleeper("b", 200);
    Thread quick = sleeper("a", 50);
    start = System.currentTimeMillis();
    slow.start();
    quick.start();
    Thread.sleep(300);
    System.out.println(log + " " + near(start, 300));
    slow.join();
    quick.join();
    System.out.println(log + " " + near(start, 400));

    Thread stopped = sleeper("c", 60000);
    start = System.currentTimeMillis();
    stopped.start();
    Thread.sleep(20);
    stopped.interrupt();
    stopped.join();
    System.out.println(log + " " + near(start, 20));
    Thread.currentThread().interrupt();
    try {
      Thread.sleep(60000);
    } catch (InterruptedException e) {
      System.out.println("interrupted " + Thread.currentThread().isInterrupted());
    }
    try {
      Thread.sleep(-1);
    } catch (IllegalArgumentException e) {
      System.out.println(e.getMessage());
    }
  }
}
