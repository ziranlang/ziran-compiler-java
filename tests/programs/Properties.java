/** Properties, the environment, and a program that another thread ends. */
public class Properties {
  static Properties first = new Properties();
  static int count; static String text;
  Properties() { count++; text = "set"; }
  public static void main(String[] args) {
    System.out.println(count + text);
    for (String n : new String[] {"java.io.tmpdir", "os.name", "os.arch", "os.version", "user.dir", "user.name", "user.home", "file.separator", "path.separator", "nothing", "java.version", "file.encoding"})
      System.out.println(n + "=" + (n.equals("java.version") ? "" : System.getProperty(n)));
    System.out.println(System.getProperty("nothing", "other") + System.setProperty("nothing", "x") + System.getProperty("nothing") + System.clearProperty("nothing") + System.getProperty("nothing"));
    System.out.println(System.getenv("HOME") + System.getenv("NO_SUCH"));
    try { System.getProperty(""); } catch (IllegalArgumentException e) { System.out.println(e.getMessage()); }
    Thread t = new Thread(() -> { while (true) { try { Thread.sleep(5); } catch (InterruptedException e) { System.out.println("int"); System.exit(7); } } });
    t.start();
    try { Thread.sleep(12); } catch (InterruptedException e) {}
    t.interrupt();
  }
}
