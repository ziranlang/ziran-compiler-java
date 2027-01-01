package java.io;

/** A reader that a library gives. */
public class LibraryReader extends Reader {
  LibrarySource source;

  public int read() throws IOException {
    return source.one();
  }

  public int read(char[] target, int start, int count) throws IOException {
    Ranges.check(start, count, target.length);
    return count == 0 ? 0 : source.many(target, start, count);
  }

  public boolean ready() throws IOException {
    return source.left() > 0;
  }

  public void close() throws IOException {
    source.close();
  }
}
