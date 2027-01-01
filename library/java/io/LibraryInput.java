package java.io;

/** A stream of bytes that a library gives. */
public class LibraryInput extends InputStream {
  LibrarySource source;

  public int read() throws IOException {
    return source.one();
  }

  public int read(byte[] target, int start, int count) throws IOException {
    Ranges.check(start, count, target.length);
    return count == 0 ? 0 : source.many(target, start, count);
  }

  public int available() throws IOException {
    return source.left();
  }

  public void close() throws IOException {
    source.close();
  }
}
