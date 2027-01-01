package java.io;

/** InputStream.nullInputStream(): open until it is closed, and without bytes. */
class EmptyInputStream extends InputStream {
  private boolean closed;

  private void open() throws IOException {
    if (closed) throw new IOException("Stream closed");
  }

  public int available() throws IOException {
    open();
    return 0;
  }

  public int read() throws IOException {
    open();
    return -1;
  }

  public int read(byte[] target, int start, int count) throws IOException {
    Ranges.check(start, count, target.length);
    if (count == 0) return 0;
    open();
    return -1;
  }

  public byte[] readAllBytes() throws IOException {
    open();
    return new byte[0];
  }

  public int readNBytes(byte[] target, int start, int count) throws IOException {
    Ranges.check(start, count, target.length);
    open();
    return 0;
  }

  public byte[] readNBytes(int count) throws IOException {
    if (count < 0) throw new IllegalArgumentException("len < 0");
    open();
    return new byte[0];
  }

  public long skip(long count) throws IOException {
    open();
    return 0;
  }

  public void skipNBytes(long count) throws IOException {
    open();
    if (count > 0) throw new EOFException();
  }

  public long transferTo(OutputStream target) throws IOException {
    if (target == null) throw new NullPointerException();
    open();
    return 0;
  }

  public void close() throws IOException {
    closed = true;
  }
}
