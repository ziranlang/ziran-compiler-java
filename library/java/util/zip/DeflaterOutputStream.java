package java.util.zip;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

public class DeflaterOutputStream extends FilterOutputStream {
  protected Deflater def;
  protected byte[] buf;
  private boolean closed;
  private final boolean syncs;
  boolean own;

  public DeflaterOutputStream(OutputStream out, Deflater def, int size, boolean syncFlush) {
    super(out);
    if (out == null || def == null) throw new NullPointerException();
    if (size <= 0) throw new IllegalArgumentException("buffer size <= 0");
    this.def = def;
    buf = new byte[size];
    syncs = syncFlush;
  }

  public DeflaterOutputStream(OutputStream out, Deflater def, int size) {
    this(out, def, size, false);
  }

  public DeflaterOutputStream(OutputStream out, Deflater def, boolean syncFlush) {
    this(out, def, 512, syncFlush);
  }

  public DeflaterOutputStream(OutputStream out, Deflater def) {
    this(out, def, 512, false);
  }

  public DeflaterOutputStream(OutputStream out, boolean syncFlush) {
    this(out, new Deflater(), 512, syncFlush);
    own = true;
  }

  public DeflaterOutputStream(OutputStream out) {
    this(out, false);
  }

  public void write(int value) throws IOException {
    write(new byte[] {(byte) value}, 0, 1);
  }

  public void write(byte[] data, int start, int count) throws IOException {
    if (def.finished()) throw new IOException("write beyond end of stream");
    if ((start | count | start + count | data.length - (start + count)) < 0) throw new IndexOutOfBoundsException();
    if (count == 0) return;
    def.setInput(data, start, count);
    while (!def.needsInput()) deflate();
  }

  public void finish() throws IOException {
    if (def.finished()) return;
    def.finish();
    while (!def.finished()) deflate();
  }

  public void close() throws IOException {
    if (closed) return;
    closed = true;
    finish();
    if (own) def.end();
    out.close();
  }

  protected void deflate() throws IOException {
    int count = def.deflate(buf, 0, buf.length);
    if (count > 0) out.write(buf, 0, count);
  }

  public void flush() throws IOException {
    if (syncs && !def.finished()) {
      int count;
      while ((count = def.deflate(buf, 0, buf.length, Deflater.SYNC_FLUSH)) > 0) {
        out.write(buf, 0, count);
        if (count < buf.length) break;
      }
    }
    out.flush();
  }
}
