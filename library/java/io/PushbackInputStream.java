package java.io;

public class PushbackInputStream extends FilterInputStream {
  protected byte[] buf;
  protected int pos;

  public PushbackInputStream(InputStream in) {
    this(in, 1);
  }

  public PushbackInputStream(InputStream in, int size) {
    super(in);
    if (size <= 0) throw new IllegalArgumentException("size <= 0");
    buf = new byte[size];
    pos = size;
  }

  private void open() throws IOException {
    if (in == null) throw new IOException("Stream closed");
  }

  public int read() throws IOException {
    open();
    return pos < buf.length ? buf[pos++] & 255 : super.read();
  }

  public int read(byte[] target, int start, int count) throws IOException {
    open();
    if (target == null) throw new NullPointerException();
    Ranges.check(start, count, target.length);
    if (count == 0) return 0;
    int ready = buf.length - pos;
    if (ready > 0) {
      if (count < ready) ready = count;
      System.arraycopy(buf, pos, target, start, ready);
      pos += ready;
      start += ready;
      count -= ready;
    }
    if (count > 0) {
      int read = super.read(target, start, count);
      return read == -1 ? (ready == 0 ? -1 : ready) : ready + read;
    }
    return ready;
  }

  public void unread(int value) throws IOException {
    open();
    if (pos == 0) throw new IOException("Push back buffer is full");
    buf[--pos] = (byte) value;
  }

  public void unread(byte[] data, int start, int count) throws IOException {
    open();
    if (count > pos) throw new IOException("Push back buffer is full");
    pos -= count;
    System.arraycopy(data, start, buf, pos, count);
  }

  public void unread(byte[] data) throws IOException {
    unread(data, 0, data.length);
  }

  public int available() throws IOException {
    open();
    int ready = buf.length - pos, more = super.available();
    return ready > Integer.MAX_VALUE - more ? Integer.MAX_VALUE : ready + more;
  }

  public long skip(long count) throws IOException {
    open();
    if (count <= 0) return 0;
    long ready = buf.length - pos;
    if (ready > 0) {
      if (count < ready) ready = count;
      pos += (int) ready;
      count -= ready;
    }
    if (count > 0) ready += super.skip(count);
    return ready;
  }

  public boolean markSupported() {
    return false;
  }

  public void mark(int limit) {}

  public void reset() throws IOException {
    throw new IOException("mark/reset not supported");
  }

  public void close() throws IOException {
    if (in == null) return;
    in.close();
    in = null;
    buf = null;
  }
}
