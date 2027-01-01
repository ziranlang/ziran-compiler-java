package java.io;

public class BufferedOutputStream extends FilterOutputStream {
  protected byte[] buf;
  protected int count;

  public BufferedOutputStream(OutputStream out) {
    this(out, 8192);
  }

  public BufferedOutputStream(OutputStream out, int size) {
    super(out);
    if (size <= 0) throw new IllegalArgumentException("Buffer size <= 0");
    buf = new byte[size];
  }

  private void send() throws IOException {
    if (count > 0) {
      out.write(buf, 0, count);
      count = 0;
    }
  }

  public void write(int value) throws IOException {
    if (count >= buf.length) send();
    buf[count++] = (byte) value;
  }

  public void write(byte[] data, int start, int size) throws IOException {
    if (size >= buf.length) {
      send();
      out.write(data, start, size);
      return;
    }
    if (size > buf.length - count) send();
    System.arraycopy(data, start, buf, count, size);
    count += size;
  }

  public void flush() throws IOException {
    send();
    out.flush();
  }
}
