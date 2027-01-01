package java.lang;

/** Where the messages about errors go: to the stream that the program has set, or to the console. */
public final class ErrorOutput {
  public interface Target {
    void take(String text);
  }

  private static Target target;

  private ErrorOutput() {}

  private static native void print(String text, int errors);

  public static void set(Target stream) {
    target = stream;
  }

  public static void write(String text) {
    if (target == null) print(text, 1);
    else target.take(text);
  }
}
