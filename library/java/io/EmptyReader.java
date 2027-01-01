package java.io;

import java.nio.CharBuffer;

/** Reader.nullReader(). */
class EmptyReader extends Reader {
  private boolean closed;

  private void open() throws IOException {
    if (closed) throw new IOException("Stream closed");
  }

  public int read() throws IOException {
    open();
    return -1;
  }

  public int read(char[] target, int start, int count) throws IOException {
    Ranges.check(start, count, target.length);
    open();
    return count == 0 ? 0 : -1;
  }

  public int read(CharBuffer target) throws IOException {
    if (target == null) throw new NullPointerException();
    open();
    return target.hasRemaining() ? -1 : 0;
  }

  public boolean ready() throws IOException {
    open();
    return false;
  }

  public long skip(long count) throws IOException {
    open();
    return 0;
  }

  public long transferTo(Writer target) throws IOException {
    if (target == null) throw new NullPointerException();
    open();
    return 0;
  }

  public void close() {
    closed = true;
  }
}
