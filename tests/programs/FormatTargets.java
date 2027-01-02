public class FormatTargets {
  static void t(String p, Object... a) {
    String r;
    try {
      r = String.format(p, a);
    } catch (RuntimeException e) {
      r = e.getClass().getSimpleName() + ": " + e.getMessage();
    }
    System.out.println(p + " -> [" + r + "]");
  }
  public static void main(String[] x) {
    for (String s : ("%- %5. %5.2 %1$ %1$- %-5 %<  %, %05. %12 %1$5 %5$5.1 %5.t %5t %-5T %.q %5q "
                     + "%-q %1$q %5.1q %$d %-$d %5$$d %1$1$d %5-d %.5.5f %5,d %1$<d %<1$d %tq %Tq "
                     + "%k %%% %5%% %-- %-5- %.1- % 5 %+5 %0 %00d %(5").split(" "))
      t(s, 1, 2, 3);
  }
}
