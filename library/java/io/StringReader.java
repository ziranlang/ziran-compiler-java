package java.io;

public class StringReader extends Reader {
  private String text;
  private final int length;
  private int next, mark;

  public StringReader(String text) {
    length = text.length();
    this.text = text;
  }

  private void open() throws IOException {
    if (text == null) throw new IOException("Stream closed");
  }

  public int read() throws IOException {
    open();
    return next < length ? text.charAt(next++) : -1;
  }

  public int read(char[] target, int start, int count) throws IOException {
    open();
    Ranges.check(start, count, target.length);
    if (count == 0) return 0;
    if (next >= length) return -1;
    int part = Math.min(length - next, count);
    for (int i = 0; i < part; i++) target[start + i] = text.charAt(next + i);
    next += part;
    return part;
  }

  public long skip(long count) throws IOException {
    open();
    if (next >= length) return 0;
    long part = Math.max(-next, Math.min(length - next, count));
    next += (int) part;
    return part;
  }

  public boolean ready() throws IOException {
    open();
    return true;
  }

  public boolean markSupported() {
    return true;
  }

  public void mark(int limit) throws IOException {
    if (limit < 0) throw new IllegalArgumentException("Read-ahead limit < 0");
    open();
    mark = next;
  }

  public void reset() throws IOException {
    open();
    next = mark;
  }

  public void close() {
    text = null;
  }
}
