import java.util.*;
public class ErrorFields {
  static class Missing extends RuntimeException {
    String name;
    Missing(String n) {
      super("no " + n);
      name = n;
    }
  }
  static class Coded extends Exception {
    final int name;
    Coded(int n) {
      super("c" + n);
      name = n;
    }
    int name() {
      return name;
    }
    String stack() {
      return "st";
    }
  }
  static class Plain extends IllegalStateException {}
  static class Told extends Exception {
    private final String message;
    private List<String> cause = new ArrayList<>();
    Told(String m) {
      super("base");
      message = m;
      cause.add(m);
    }
    @Override
    public String getMessage() {
      return "[" + message + cause + super.getMessage() + "]";
    }
    String message() {
      return message;
    }
  }
  static class More extends Told {
    String message = "more";
    More() {
      super("told");
    }
    String both() {
      return message + super.message();
    }
  }
  public static void main(String[] a) {
    try {
      throw new Missing("x");
    } catch (Missing e) {
      System.out.println(e.name + e + e.getMessage());
    }
    try {
      throw new Coded(4);
    } catch (Coded e) {
      System.out.println(e.name + 1 + e.name() + " " + e + e.stack());
    }
    try {
      throw new Plain();
    } catch (RuntimeException e) {
      System.out.println(e + e.getClass().getSimpleName() + e.getClass().getName());
    }
    try {
      Object o = null;
      o.toString();
    } catch (Exception e) {
      System.out.println(e.getClass());
    }
    try {
      throw new More();
    } catch (Told e) {
      System.out.println(e + " " + e.message() + ((More) e).both() + e.getCause()
          + e.getLocalizedMessage());
    }
  }
}
