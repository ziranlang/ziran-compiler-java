package java.util.zip;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

public class InflaterOutputStream extends FilterOutputStream {
  protected final Inflater inf;
  protected final byte[] buf;
  private final boolean own;
  private boolean closed;

  private InflaterOutputStream(OutputStream out, Inflater inf, int size, boolean own) {
    super(out);
    if (out == null) throw new NullPointerException("Null output");
    if (inf == null) throw new NullPointerException("Null inflater");
    if (size <= 0) throw new IllegalArgumentException("Buffer size < 1");
    this.inf = inf;
    this.own = own;
    buf = new byte[size];
  }

  public InflaterOutputStream(OutputStream out) {
    this(out, new Inflater(), 512, true);
  }

  public InflaterOutputStream(OutputStream out, Inflater inf) {
    this(out, inf, 512, false);
  }

  public InflaterOutputStream(OutputStream out, Inflater inf, int size) {
    this(out, inf, size, false);
  }

  private void open() throws IOException {
    if (closed) throw new IOException("Stream closed");
  }

  public void close() throws IOException {
    if (closed) return;
    try {
      finish();
    } finally {
      out.close();
      closed = true;
    }
  }

  public void flush() throws IOException {
    open();
    if (!inf.finished()) {
      try {
        while (!inf.finished() && !inf.needsInput()) {
          int size = inf.inflate(buf, 0, buf.length);
          if (size < 1) break;
          out.write(buf, 0, size);
        }
      } catch (DataFormatException error) {
        throw new ZipException(error.getMessage() == null ? "Invalid ZLIB data format" : error.getMessage());
      }
    }
    super.flush();
  }

  public void finish() throws IOException {
    open();
    flush();
    if (own) inf.end();
  }

  public void write(int value) throws IOException {
    write(new byte[] {(byte) value}, 0, 1);
  }

  public void write(byte[] data, int start, int count) throws IOException {
    open();
    if (data == null) throw new NullPointerException("Null buffer for read");
    if (start < 0 || count < 0 || count > data.length - start) throw new IndexOutOfBoundsException();
    if (count == 0) return;
    try {
      inf.setInput(data, start, count);
      for (;;) {
        int size;
        do {
          size = inf.inflate(buf, 0, buf.length);
          if (size > 0) out.write(buf, 0, size);
        } while (size > 0);
        if (inf.finished()) break;
        if (inf.needsDictionary()) throw new ZipException("ZLIB dictionary missing");
        if (inf.needsInput()) break;
      }
    } catch (DataFormatException error) {
      throw new ZipException(error.getMessage() == null ? "Invalid ZLIB data format" : error.getMessage());
    }
  }
}
