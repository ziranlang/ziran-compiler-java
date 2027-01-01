package java.io;

public class StringWriter extends Writer {
  private final StringBuffer text;

  public StringWriter() {
    text = new StringBuffer();
    lock = text;
  }

  public StringWriter(int size) {
    if (size < 0) throw new IllegalArgumentException("Negative buffer size");
    text = new StringBuffer(size);
    lock = text;
  }

  public void write(int unit) {
    text.append((char) unit);
  }

  public void write(char[] data, int start, int count) {
    Ranges.check(start, count, data.length);
    if (count > 0) text.append(data, start, count);
  }

  public void write(String more) {
    text.append(more);
  }

  public void write(String more, int start, int count) {
    text.append(more, start, start + count);
  }

  public StringWriter append(CharSequence more) {
    write(String.valueOf(more));
    return this;
  }

  public StringWriter append(CharSequence more, int start, int end) {
    return append(more == null ? "null".substring(start, end) : more.subSequence(start, end).toString());
  }

  public StringWriter append(char unit) {
    write(unit);
    return this;
  }

  public String toString() {
    return text.toString();
  }

  public StringBuffer getBuffer() {
    return text;
  }

  public void flush() {}

  public void close() throws IOException {}
}
