package java.io;

/** The lines of a reader for lines(), read when the stream asks for them. */
class LineCursor {
  private final BufferedReader in;
  private String line;

  LineCursor(BufferedReader in) {
    this.in = in;
  }

  boolean more() {
    try {
      if (line == null) line = in.readLine();
      return line != null;
    } catch (IOException error) {
      throw new UncheckedIOException(error);
    }
  }

  String take() {
    String text = line;
    line = null;
    return text;
  }
}
