package java.io;

import java.nio.charset.Charset;

public class ByteArrayOutputStream extends OutputStream {
  protected byte[] buf;
  protected int count;

  public ByteArrayOutputStream() {
    this(32);
  }

  public ByteArrayOutputStream(int size) {
    if (size < 0) throw new IllegalArgumentException("Negative initial size: " + size);
    buf = new byte[size];
  }

  private void room(int size) {
    if (size <= buf.length) return;
    byte[] more = new byte[Math.max(size, buf.length * 2)];
    System.arraycopy(buf, 0, more, 0, count);
    buf = more;
  }

  public void write(int value) {
    room(count + 1);
    buf[count++] = (byte) value;
  }

  public void write(byte[] data, int start, int size) {
    Ranges.check(start, size, data.length);
    room(count + size);
    System.arraycopy(data, start, buf, count, size);
    count += size;
  }

  public void writeBytes(byte[] data) {
    write(data, 0, data.length);
  }

  public void writeTo(OutputStream target) throws IOException {
    target.write(buf, 0, count);
  }

  public void reset() {
    count = 0;
  }

  public byte[] toByteArray() {
    byte[] data = new byte[count];
    System.arraycopy(buf, 0, data, 0, count);
    return data;
  }

  public int size() {
    return count;
  }

  public String toString() {
    return Encoding.text(buf, 0, count, Encoding.UTF8);
  }

  public String toString(String charset) throws UnsupportedEncodingException {
    return Encoding.text(buf, 0, count, Encoding.named(charset));
  }

  public String toString(Charset charset) {
    return Encoding.text(buf, 0, count, Encoding.of(charset));
  }

  @Deprecated
  public String toString(int high) {
    StringBuilder text = new StringBuilder();
    for (int i = 0; i < count; i++) text.append((char) ((high & 255) << 8 | buf[i] & 255));
    return text.toString();
  }

  public void close() throws IOException {}
}
