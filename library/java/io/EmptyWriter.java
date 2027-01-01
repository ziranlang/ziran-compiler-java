package java.io;

/** Writer.nullWriter(). */
class EmptyWriter extends Writer {
  private boolean closed;

  private void open() throws IOException {
    if (closed) throw new IOException("Stream closed");
  }

  public void write(int unit) throws IOException {
    open();
  }

  public void write(char[] data, int start, int count) throws IOException {
    Ranges.check(start, count, data.length);
    open();
  }

  public void write(String text) throws IOException {
    if (text == null) throw new NullPointerException();
    open();
  }

  public void write(String text, int start, int count) throws IOException {
    Ranges.check(start, count, text.length());
    open();
  }

  public Writer append(CharSequence text) throws IOException {
    open();
    return this;
  }

  public Writer append(CharSequence text, int start, int end) throws IOException {
    open();
    if (text != null) Ranges.text(start, end, text.length());
    return this;
  }

  public Writer append(char unit) throws IOException {
    open();
    return this;
  }

  public void flush() throws IOException {
    open();
  }

  public void close() throws IOException {
    closed = true;
  }
}
