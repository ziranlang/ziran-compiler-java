package java.io;

/** The standard output or the standard errors of the program, which get texts at once. */
public final class ConsoleStream extends PrintStream {
  private final boolean errors;

  public ConsoleStream(FileDescriptor file) {
    super(new FileOutputStream(file));
    errors = file == FileDescriptor.err;
  }

  private static native void print(String text, int errors);

  void send(String text) {
    if (out == null) setError();
    else print(text, errors ? 1 : 0);
  }
}
