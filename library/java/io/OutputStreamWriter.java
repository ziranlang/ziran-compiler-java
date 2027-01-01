package java.io;

import java.nio.charset.Charset;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.CodingErrorAction;

public class OutputStreamWriter extends Writer {
  private final OutputStream out;
  private final Encoder encoder;
  private boolean closed;

  public OutputStreamWriter(OutputStream out) {
    super(out);
    this.out = out;
    encoder = new Encoder(Encoding.UTF8, false);
  }

  public OutputStreamWriter(OutputStream out, String charset) throws UnsupportedEncodingException {
    super(out);
    if (charset == null) throw new NullPointerException("charsetName");
    this.out = out;
    encoder = new Encoder(Encoding.named(charset), false);
  }

  public OutputStreamWriter(OutputStream out, Charset charset) {
    super(out);
    this.out = out;
    encoder = new Encoder(Encoding.of(charset), false);
  }

  public OutputStreamWriter(OutputStream out, CharsetEncoder encoder) {
    super(out);
    if (encoder == null) throw new NullPointerException("charset encoder");
    this.out = out;
    boolean strict = encoder.malformedInputAction() == CodingErrorAction.REPORT;
    this.encoder = new Encoder(Encoding.of(encoder.charset()), strict);
  }

  private void open() throws IOException {
    if (closed) throw new IOException("Stream closed");
  }

  public String getEncoding() {
    return closed ? null : encoder.historical();
  }

  /** Passes the bytes on. Only flush() flushes the stream as well. */
  void flushBuffer() throws IOException {
    open();
    if (encoder.count > 0) {
      int count = encoder.count;
      encoder.count = 0;
      out.write(encoder.bytes, 0, count);
    }
  }

  private void full() throws IOException {
    if (encoder.count >= 8192) flushBuffer();
  }

  public void write(int unit) throws IOException {
    open();
    encoder.put(unit & 65535);
    full();
  }

  public void write(char[] data, int start, int count) throws IOException {
    open();
    if (start < 0 || start > data.length || count < 0 || start + count > data.length || start + count < 0)
      throw new IndexOutOfBoundsException();
    for (int i = 0; i < count; i++) {
      encoder.put(data[start + i]);
      if (encoder.count >= 8192) flushBuffer();
    }
  }

  public void write(String text, int start, int count) throws IOException {
    if (count < 0) throw new IndexOutOfBoundsException();
    Ranges.text(start, start + count, text.length());
    open();
    for (int i = 0; i < count; i++) {
      encoder.put(text.charAt(start + i));
      if (encoder.count >= 8192) flushBuffer();
    }
  }

  public void flush() throws IOException {
    flushBuffer();
    out.flush();
  }

  public void close() throws IOException {
    if (closed) return;
    try {
      encoder.finish();
      flushBuffer();
      out.flush();
    } finally {
      closed = true;
      out.close();
    }
  }
}
