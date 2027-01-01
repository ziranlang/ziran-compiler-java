public class EngineErrors {
  static int z = 0;
  public static void main(String[] args) {
    try {
      System.out.println(1 / z);
    } catch (ArithmeticException e) {
      System.out.println(e.getMessage() + " " + e);
    }
    try {
      Integer.parseInt("x");
    } catch (NumberFormatException e) {
      System.out.println(e.getMessage() + " " + e);
    }
    try {
      Integer.parseInt("");
    } catch (IllegalArgumentException e) {
      System.out.println(e.getMessage() + " " + e);
    }
    try {
      Float.parseFloat("1x");
    } catch (RuntimeException e) {
      System.out.println(e.getMessage() + " " + e);
    }
    try {
      Integer.parseInt("99999999999");
    } catch (Exception e) {
      System.out.println(e.getMessage() + " " + e);
    }
    try {
      String.format("%d", 2f);
    } catch (Exception e) {
      System.out.println(e.getMessage() + " " + e);
    }
    try {
      throw new IllegalStateException("IllegalStateException: no");
    } catch (Exception e) {
      System.out.println(e.getMessage() + " " + e);
    }
    try {
      throw new IllegalStateException();
    } catch (Exception e) {
      System.out.println(e.getMessage() + " " + e);
    }
  }
}
