package java.io;

/** A stream for bytes that a library gives. */
public class LibraryOutput extends OutputStream {
  LibraryTarget target;

  public void write(int value) throws IOException {
    target.one(value);
  }

  public void write(byte[] data, int start, int count) throws IOException {
    Ranges.check(start, count, data.length);
    target.many(data, start, count);
  }

  public void flush() throws IOException {
    target.flush();
  }

  public void close() throws IOException {
    target.close();
  }
}
