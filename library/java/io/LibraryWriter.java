package java.io;

/** A writer that a library gives. */
public class LibraryWriter extends Writer {
  LibraryTarget target;

  public void write(int unit) throws IOException {
    target.one(unit);
  }

  public void write(char[] data, int start, int count) throws IOException {
    Ranges.check(start, count, data.length);
    target.many(data, start, count);
  }

  public void write(String text, int start, int count) throws IOException {
    target.many(text.substring(start, start + count), 0, count);
  }

  public void flush() throws IOException {
    target.flush();
  }

  public void close() throws IOException {
    target.close();
  }
}
