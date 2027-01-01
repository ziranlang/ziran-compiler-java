package java.io;

/** OutputStream.nullOutputStream(), which drops everything until it is closed. */
class EmptyOutputStream extends OutputStream {
  private boolean closed;

  private void open() throws IOException {
    if (closed) throw new IOException("Stream closed");
  }

  public void write(int value) throws IOException {
    open();
  }

  public void write(byte[] data, int start, int count) throws IOException {
    Ranges.check(start, count, data.length);
    open();
  }

  public void close() {
    closed = true;
  }
}
