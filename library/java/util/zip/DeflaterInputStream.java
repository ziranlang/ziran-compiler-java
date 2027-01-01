package java.util.zip;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

public class DeflaterInputStream extends FilterInputStream {
  protected final Deflater def;
  protected final byte[] buf;
  private final boolean own;
  private boolean ended;

  private DeflaterInputStream(InputStream in, Deflater def, int size, boolean own) {
    super(in);
    if (in == null) throw new NullPointerException("Null input");
    if (def == null) throw new NullPointerException("Null deflater");
    if (size < 1) throw new IllegalArgumentException("Buffer size < 1");
    this.def = def;
    this.own = own;
    buf = new byte[size];
  }

  public DeflaterInputStream(InputStream in) {
    this(in, new Deflater(), 512, true);
  }

  public DeflaterInputStream(InputStream in, Deflater def) {
    this(in, def, 512, false);
  }

  public DeflaterInputStream(InputStream in, Deflater def, int size) {
    this(in, def, size, false);
  }

  private void open() throws IOException {
    if (in == null) throw new IOException("Stream closed");
  }

  public void close() throws IOException {
    if (in == null) return;
    if (own) def.end();
    in.close();
    in = null;
  }

  public int read() throws IOException {
    byte[] one = new byte[1];
    return read(one, 0, 1) <= 0 ? -1 : one[0] & 255;
  }

  public int read(byte[] target, int start, int count) throws IOException {
    open();
    if (target == null) throw new NullPointerException("Null buffer for read");
    if (start < 0 || count < 0 || count > target.length - start) throw new IndexOutOfBoundsException();
    if (count == 0) return 0;
    int done = 0;
    while (count > 0 && !def.finished()) {
      if (def.needsInput()) {
        int size = in.read(buf, 0, buf.length);
        if (size < 0) def.finish();
        else if (size > 0) def.setInput(buf, 0, size);
      }
      int part = def.deflate(target, start, count);
      done += part;
      start += part;
      count -= part;
    }
    if (done == 0 && def.finished()) {
      ended = true;
      return -1;
    }
    return done;
  }

  public long skip(long count) throws IOException {
    if (count < 0) throw new IllegalArgumentException("negative skip length");
    open();
    byte[] room = new byte[512];
    int left = (int) Math.min(count, Integer.MAX_VALUE), done = 0;
    while (left > 0) {
      int size = read(room, 0, Math.min(left, room.length));
      if (size < 0) break;
      done += size;
      left -= size;
    }
    return done;
  }

  public int available() throws IOException {
    open();
    return ended ? 0 : 1;
  }

  public boolean markSupported() {
    return false;
  }

  public void mark(int limit) {}

  public void reset() throws IOException {
    throw new IOException("mark/reset not supported");
  }
}
