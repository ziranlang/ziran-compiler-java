package java.util.zip;

import java.io.EOFException;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

public class InflaterInputStream extends FilterInputStream {
  protected Inflater inf;
  protected byte[] buf;
  protected int len;
  private boolean closed, ended;
  boolean own;

  public InflaterInputStream(InputStream in, Inflater inf, int size) {
    super(in);
    if (in == null || inf == null) throw new NullPointerException();
    if (size <= 0) throw new IllegalArgumentException("buffer size <= 0");
    this.inf = inf;
    buf = new byte[size];
  }

  public InflaterInputStream(InputStream in, Inflater inf) {
    this(in, inf, 512);
  }

  public InflaterInputStream(InputStream in) {
    this(in, new Inflater(), 512);
    own = true;
  }

  private void open() throws IOException {
    if (closed) throw new IOException("Stream closed");
  }

  public int read() throws IOException {
    open();
    byte[] one = new byte[1];
    return read(one, 0, 1) == -1 ? -1 : one[0] & 255;
  }

  public int read(byte[] target, int start, int count) throws IOException {
    open();
    if (target == null) throw new NullPointerException();
    if (start < 0 || count < 0 || count > target.length - start) throw new IndexOutOfBoundsException();
    if (count == 0) return 0;
    try {
      int size;
      while ((size = inf.inflate(target, start, count)) == 0) {
        if (inf.finished() || inf.needsDictionary()) {
          ended = true;
          return -1;
        }
        if (inf.needsInput()) fill();
      }
      return size;
    } catch (DataFormatException error) {
      throw new ZipException(error.getMessage() == null ? "Invalid ZLIB data format" : error.getMessage());
    }
  }

  public int available() throws IOException {
    open();
    return ended ? 0 : 1;
  }

  public long skip(long count) throws IOException {
    if (count < 0) throw new IllegalArgumentException("negative skip length");
    open();
    byte[] room = new byte[512];
    int left = (int) Math.min(count, Integer.MAX_VALUE), done = 0;
    while (left > 0) {
      int size = read(room, 0, Math.min(left, room.length));
      if (size == -1) {
        ended = true;
        break;
      }
      done += size;
      left -= size;
    }
    return done;
  }

  public void close() throws IOException {
    if (closed) return;
    if (own) inf.end();
    in.close();
    closed = true;
  }

  protected void fill() throws IOException {
    open();
    len = in.read(buf, 0, buf.length);
    if (len == -1) throw new EOFException("Unexpected end of ZLIB input stream");
    inf.setInput(buf, 0, len);
  }

  public boolean markSupported() {
    return false;
  }

  public void mark(int limit) {}

  public void reset() throws IOException {
    throw new IOException("mark/reset not supported");
  }
}
