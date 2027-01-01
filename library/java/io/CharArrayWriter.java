package java.io;

public class CharArrayWriter extends Writer {
  protected char[] buf;
  protected int count;

  public CharArrayWriter() {
    this(32);
  }

  public CharArrayWriter(int size) {
    if (size < 0) throw new IllegalArgumentException("Negative initial size: " + size);
    buf = new char[size];
  }

  private void room(int size) {
    if (size <= buf.length) return;
    char[] more = new char[Math.max(buf.length * 2, size)];
    System.arraycopy(buf, 0, more, 0, count);
    buf = more;
  }

  public void write(int unit) {
    room(count + 1);
    buf[count++] = (char) unit;
  }

  public void write(char[] data, int start, int size) {
    Ranges.check(start, size, data.length);
    if (size == 0) return;
    room(count + size);
    System.arraycopy(data, start, buf, count, size);
    count += size;
  }

  public void write(String text, int start, int size) {
    room(count + size);
    Ranges.text(start, start + size, text.length());
    for (int i = 0; i < size; i++) buf[count++] = text.charAt(start + i);
  }

  public void writeTo(Writer target) throws IOException {
    target.write(buf, 0, count);
  }

  public CharArrayWriter append(CharSequence text) {
    String added = String.valueOf(text);
    write(added, 0, added.length());
    return this;
  }

  public CharArrayWriter append(CharSequence text, int start, int end) {
    return append(text == null ? "null".substring(start, end) : text.subSequence(start, end).toString());
  }

  public CharArrayWriter append(char unit) {
    write(unit);
    return this;
  }

  public void reset() {
    count = 0;
  }

  public char[] toCharArray() {
    char[] data = new char[count];
    System.arraycopy(buf, 0, data, 0, count);
    return data;
  }

  public int size() {
    return count;
  }

  public String toString() {
    return new String(buf, 0, count);
  }

  public void flush() {}

  public void close() {}
}
