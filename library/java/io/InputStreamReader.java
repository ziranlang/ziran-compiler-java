package java.io;

import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;

public class InputStreamReader extends Reader {
  private final InputStream in;
  private final Decoder decoder;
  private boolean closed;

  public InputStreamReader(InputStream in) {
    super(in);
    this.in = in;
    decoder = new Decoder(in, Encoding.UTF8, false);
  }

  public InputStreamReader(InputStream in, String charset) throws UnsupportedEncodingException {
    super(in);
    this.in = in;
    decoder = new Decoder(in, Encoding.named(charset), false);
  }

  public InputStreamReader(InputStream in, Charset charset) {
    super(in);
    this.in = in;
    decoder = new Decoder(in, Encoding.of(charset), false);
  }

  public InputStreamReader(InputStream in, CharsetDecoder decoder) {
    super(in);
    if (decoder == null) throw new NullPointerException("charset decoder");
    this.in = in;
    boolean strict = decoder.malformedInputAction() == CodingErrorAction.REPORT;
    this.decoder = new Decoder(in, Encoding.of(decoder.charset()), strict);
  }

  private void open() throws IOException {
    if (closed) throw new IOException("Stream closed");
  }

  public String getEncoding() {
    return closed ? null : decoder.historical();
  }

  public int read() throws IOException {
    open();
    return decoder.next();
  }

  public int read(char[] target, int start, int count) throws IOException {
    open();
    if (start < 0 || start > target.length || count < 0 || start + count > target.length || start + count < 0)
      throw new IndexOutOfBoundsException();
    int done = 0;
    while (done < count && (done == 0 || decoder.ready())) {
      int unit = decoder.next();
      if (unit < 0) return done == 0 ? -1 : done;
      target[start + done++] = (char) unit;
    }
    return done;
  }

  public boolean ready() throws IOException {
    open();
    return decoder.ready();
  }

  public void close() throws IOException {
    if (closed) return;
    closed = true;
    in.close();
  }
}
