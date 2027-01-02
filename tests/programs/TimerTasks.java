import java.util.*;
public class TimerTasks {
  public static void main(String[] args) throws Exception {
    Timer t = new Timer("tick");
    int[] n = {0};
    StringBuffer log = new StringBuffer();
    TimerTask rep = new TimerTask() {
      public void run() {
        log.append("r").append(n[0]++);
        if (n[0] == 3) {
          System.out.println(cancel());
        }
      }
    };
    TimerTask once = new TimerTask() {
      public void run() {
        log.append("once ").append(Thread.currentThread().getName());
      }
    };
    t.schedule(rep, 5, 10);
    t.schedule(once, 60);
    TimerTask never = new TimerTask() {
      public void run() {
        log.append("BAD");
      }
    };
    t.schedule(never, 30);
    System.out.println(never.cancel() + " " + never.cancel());
    try {
      t.schedule(once, 5);
    } catch (IllegalStateException e) {
      System.out.println(e.getMessage());
    }
    try {
      t.schedule(new TimerTask() {
        public void run() {
        }
      }, -5);
    } catch (IllegalArgumentException e) {
      System.out.println(e.getMessage());
    }
    Thread.sleep(120);
    System.out.println(log + " " + t.purge());
    t.cancel();
    try {
      t.scheduleAtFixedRate(new TimerTask() {
        public void run() {
        }
      }, 5, 5);
    } catch (IllegalStateException e) {
      System.out.println(e.getMessage());
    }
  }
}
