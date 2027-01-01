public class ClonedRecords implements Runnable, Cloneable {
  int x = 3;
  public void run() {
  }
  public static void main(String[] a) throws Exception {
    Object b = new ClonedRecords();
    System.out.println(b instanceof Cloneable);
    Object c = "x";
    System.out.println(c instanceof Cloneable);
  }
}
