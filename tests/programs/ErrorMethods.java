public class ErrorMethods {
  static class Mine extends RuntimeException { Mine(String m) { super(m); } }
  public static void main(String[] s) {
    try { throw new RuntimeException("bad", new IllegalStateException("inner")); }
    catch (RuntimeException e) { System.out.println(e.getMessage() + " " + e.getCause().getMessage() + " " + e.getLocalizedMessage() + " " + e); System.out.println(e.getSuppressed().length + " " + (e.getStackTrace().length > 0)); e.addSuppressed(new RuntimeException("more")); System.out.println(e.getSuppressed().length + e.getSuppressed()[0].getMessage()); }
    try { throw new Mine("own"); } catch (RuntimeException e) { System.out.println(e.getMessage() + e.getLocalizedMessage() + (e instanceof RuntimeException)); }
    RuntimeException g = new RuntimeException("late"); g.initCause(new Exception("why")); System.out.println(g.getCause()); g.fillInStackTrace(); g.setStackTrace(new StackTraceElement[0]);
  } }
