/** The exact methods of Math name the type that overflows. */
public class ExactMath {
  static void t(Runnable r) { try { r.run(); System.out.println("none"); } catch (ArithmeticException e) { System.out.println(e + "|" + e.getMessage()); } }
  public static void main(String[] args) {
    t(() -> Math.addExact(Integer.MAX_VALUE, 1));
    t(() -> Math.addExact(5L, Long.MAX_VALUE));
    t(() -> Math.toIntExact(1L << 40));
    t(() -> Math.multiplyExact(1 << 20, 1 << 20));
    t(() -> Math.negateExact(Integer.MIN_VALUE));
    t(() -> System.out.println(1 / (args.length - args.length)));
    t(() -> System.out.println(1L % (args.length - args.length)));
    t(() -> Math.floorDiv(4, 0));
    t(() -> Math.incrementExact(5));
    t(() -> { throw new ArithmeticException("own"); });
    t(() -> { throw new ArithmeticException(); });
  }
}
