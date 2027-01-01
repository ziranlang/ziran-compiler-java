package java.io;

public class BufferedInputStream extends FilterInputStream {
  protected volatile byte[] buf;
  protected int count, pos, markpos = -1, marklimit;

  public BufferedInputStream(InputStream in) {
    this(in, 8192);
  }

  public BufferedInputStream(InputStream in, int size) {
    super(in);
    if (size <= 0) throw new IllegalArgumentException("Buffer size <= 0");
    buf = new byte[size];
  }

  private void open() throws IOException {
    if (buf == null || in == null) throw new IOException("Stream closed");
  }

  /** Reads more, and keeps what reset() can go back to. */
  private void fill() throws IOException {
    if (markpos < 0) pos = 0;
    else if (pos >= buf.length) {
      if (markpos > 0) {
        int kept = pos - markpos;
        System.arraycopy(buf, markpos, buf, 0, kept);
        pos = kept;
        markpos = 0;
      } else if (buf.length >= marklimit) {
        markpos = -1;
        pos = 0;
      } else {
        byte[] more = new byte[Math.min(pos * 2, marklimit)];
        System.arraycopy(buf, 0, more, 0, pos);
        buf = more;
      }
    }
    count = pos;
    int read = in.read(buf, pos, buf.length - pos);
    if (read > 0) count = read + pos;
  }

  public int read() throws IOException {
    if (pos >= count) {
      open();
      fill();
      if (pos >= count) return -1;
    }
    open();
    return buf[pos++] & 255;
  }

  private int some(byte[] target, int start, int wanted) throws IOException {
    int ready = count - pos;
    if (ready <= 0) {
      if (wanted >= buf.length && markpos < 0) return in.read(target, start, wanted);
      fill();
      ready = count - pos;
      if (ready <= 0) return -1;
    }
    int part = Math.min(ready, wanted);
    System.arraycopy(buf, pos, target, start, part);
    pos += part;
    return part;
  }

  public int read(byte[] target, int start, int wanted) throws IOException {
    open();
    if ((start | wanted | (start + wanted) | (target.length - (start + wanted))) < 0) throw new IndexOutOfBoundsException();
    if (wanted == 0) return 0;
    int done = 0;
    for (;;) {
      int read = some(target, start + done, wanted - done);
      if (read <= 0) return done == 0 ? read : done;
      done += read;
      if (done >= wanted || in.available() <= 0) return done;
    }
  }

  public long skip(long wanted) throws IOException {
    open();
    if (wanted <= 0) return 0;
    long ready = count - pos;
    if (ready <= 0) {
      if (markpos < 0) return in.skip(wanted);
      fill();
      ready = count - pos;
      if (ready <= 0) return 0;
    }
    long skipped = Math.min(ready, wanted);
    pos += (int) skipped;
    return skipped;
  }

  public int available() throws IOException {
    open();
    int ready = count - pos, more = in.available();
    return ready > Integer.MAX_VALUE - more ? Integer.MAX_VALUE : ready + more;
  }

  public void mark(int limit) {
    marklimit = limit;
    markpos = pos;
  }

  public void reset() throws IOException {
    open();
    if (markpos < 0) throw new IOException("Resetting to invalid mark");
    pos = markpos;
  }

  public boolean markSupported() {
    return true;
  }

  public void close() throws IOException {
    InputStream source = in;
    buf = null;
    count = pos = 0;
    in = null;
    if (source != null) source.close();
  }
}
