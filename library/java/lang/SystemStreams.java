package java.lang;

import java.io.BufferedInputStream;
import java.io.ConsoleStream;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.PrintStream;

/** The streams of System as values, which a program can replace. */
public final class SystemStreams {
  public static InputStream in = new BufferedInputStream(new FileInputStream(FileDescriptor.in));
  public static PrintStream out = new ConsoleStream(FileDescriptor.out), err = new ConsoleStream(FileDescriptor.err);

  static {
    ErrorOutput.set(text -> err.print(text));
  }

  private SystemStreams() {}

  public static void setIn(InputStream stream) {
    in = stream;
  }

  public static void setOut(PrintStream stream) {
    out = stream;
  }

  public static void setErr(PrintStream stream) {
    err = stream;
  }
}
