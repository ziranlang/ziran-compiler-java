public class TypeTests {
  static String kind(Object value) {
    if (value instanceof int[]) {
      return "ints " + ((int[]) value).length;
    }
    if (value instanceof String[]) {
      return "texts " + ((String[]) value)[0];
    }
    if (value instanceof Object[]) {
      return "objects " + ((Object[]) value).length;
    }
    return "other";
  }

  static String wrapped(Runnable action) {
    try {
      action.run();
      return "done";
    } catch (Exception e) {
      RuntimeException outer = new RuntimeException(e);
      String message = e.getMessage();
      return outer.getMessage() + " / " + (message == null ? "none" : message.length());
    }
  }

  static void fail(String message) {
    throw new IllegalStateException(message);
  }

  public static void main(String[] args) {
    System.out.println(kind(new int[3]));
    System.out.println(kind(new String[] {"a"}));
    System.out.println(kind(new Object[] {1, "b"}));
    System.out.println(kind(new float[1]));
    System.out.println(kind("text"));
    System.out.println(wrapped(() -> fail("broken")));
    System.out.println(wrapped(() -> fail(null)));
    System.out.println(wrapped(() -> {}));
  }
}
