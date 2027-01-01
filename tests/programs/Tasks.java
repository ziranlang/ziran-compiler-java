/** Threads from any Runnable, which use fields and have names. */
public class Tasks {
  int ran;
  String log = "";

  int twice() {
    return ran * 2;
  }

  void go() throws InterruptedException {
    Runnable plain = () -> log += "plain " + Thread.currentThread().getName();
    Thread first = new Thread(plain);
    first.start();
    first.join();
    Thread second = new Thread(
        new Runnable() {
          @Override
          public void run() {
            for (int i = 0; i < 3; i++) {
              ran++;
              log += " " + i + twice();
              try {
                Thread.sleep(5);
              } catch (InterruptedException e) {
                log += "!";
              }
            }
          }
        },
        "worker");
    second.start();
    second.join();
    log += " " + second.getName() + " " + second.isAlive();
  }

  public static void main(String[] args) throws InterruptedException {
    Tasks tasks = new Tasks();
    tasks.go();
    System.out.println(tasks.log + " " + tasks.ran + " " + Thread.currentThread().getName());
  }
}
