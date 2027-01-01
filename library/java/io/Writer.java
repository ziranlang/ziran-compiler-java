package java.io;

public abstract class Writer implements Appendable, Closeable, Flushable {
  protected Object lock;

  protected Writer() {
    lock = this;
  }

  protected Writer(Object lock) {
    if (lock == null) throw new NullPointerException();
    this.lock = lock;
  }

  public static Writer nullWriter() {
    return new EmptyWriter();
  }

  public void write(int unit) throws IOException {
    char[] one = {(char) unit};
    write(one, 0, 1);
  }

  public void write(char[] data) throws IOException {
    write(data, 0, data.length);
  }

  public abstract void write(char[] data, int start, int count) throws IOException;

  public void write(String text) throws IOException {
    write(text, 0, text.length());
  }

  public void write(String text, int start, int count) throws IOException {
    Ranges.text(start, start + count, text.length());
    char[] data = new char[count];
    for (int i = 0; i < count; i++) data[i] = text.charAt(start + i);
    write(data, 0, count);
  }

  public Writer append(CharSequence text) throws IOException {
    write(String.valueOf(text));
    return this;
  }

  public Writer append(CharSequence text, int start, int end) throws IOException {
    return append(text == null ? "null".substring(start, end) : text.subSequence(start, end).toString());
  }

  public Writer append(char unit) throws IOException {
    write(unit);
    return this;
  }

  public abstract void flush() throws IOException;

  public abstract void close() throws IOException;
}
