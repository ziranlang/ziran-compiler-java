/** The variable of a catch clause takes another value. */
public class CaughtCause {
  static class Lost extends RuntimeException {
    Lost(String text, Throwable cause) { super(text, cause); }
  }

  static void fail(int depth) {
    if (depth == 0) throw new IllegalStateException("bottom");
    try {
      fail(depth - 1);
    } catch (IllegalStateException | Lost e) {
      throw new Lost("level " + depth, e);
    }
  }

  public static void main(String[] args) {
    try {
      fail(3);
    } catch (Throwable error) {
      while (error != null) {
        System.out.println(error.getMessage());
        error = error.getCause();
      }
    }
    try {
      fail(1);
    } catch (Lost error) {
      error = new Lost("other", error);
      System.out.println(error.getMessage() + " " + error.getCause().getMessage());
    }
  }
}
