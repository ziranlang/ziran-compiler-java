public class ExceptionFlow {
  static class CheckEx extends Exception {
    CheckEx(String m) {
      super(m);
    }
  }
  static class Deep extends CheckEx {
    int n;
    Deep(int n) {
      super("deep" + n);
      this.n = n;
    }
  }
  static class Plain extends RuntimeException {}
  static class Arg extends IllegalArgumentException {
    Arg(Throwable t) {
      super("arg", t);
    }
  }
  static void t(int k) throws Exception {
    switch (k) {
      case 0:
        throw new Deep(4);
      case 1:
        throw new Plain();
      case 2:
        throw new Arg(new RuntimeException("in"));
      case 3:
        int z = 0;
        System.out.println(1 / z);
        break;
      case 4:
        Object o = null;
        o.toString();
        break;
      case 5:
        throw new IllegalStateException("st");
      case 6:
        int[] a = new int[2];
        a[2] = 3;
        break;
      case 7:
        Integer.parseInt("x");
        break;
      case 8:
        throw new CheckEx(null);
      default:
        System.out.println("none");
    }
  }
  public static void main(String[] args) {
    for (int i = 0; i < 10; i++) {
      try {
        t(i);
      } catch (Deep e) {
        System.out.println("deep " + e.n + e.getMessage() + " " + e);
      } catch (IllegalArgumentException | IllegalStateException e) {
        System.out.println("iae " + e.getMessage());
      } catch (NullPointerException e) {
        System.out.println("npe");
      } catch (ArithmeticException e) {
        System.out.println("ar " + e.getMessage() + " " + e);
      } catch (IndexOutOfBoundsException e) {
        System.out.println("oob");
      } catch (RuntimeException e) {
        System.out.println("rt " + e.getMessage() + " " + e);
      } catch (Exception e) {
        System.out.println("ex " + e.getMessage() + " " + e);
      } finally {
        System.out.println("f" + i);
      }
    }
    try {
      throw new Plain();
    } catch (final RuntimeException e) {
      System.out.println(e);
    }
    try {
      throw new Deep(1);
    } catch (CheckEx e) {
      System.out.println(e.getMessage());
    }
    int[] s = {1, 2, 3, 4, 5};
    System.arraycopy(s, 0, s, 1, 3);
    System.out.println(s[0] + "" + s[1] + s[2] + s[3] + s[4]);
  }
}
