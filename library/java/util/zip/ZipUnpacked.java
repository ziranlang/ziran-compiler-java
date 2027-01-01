package java.util.zip;

import java.io.IOException;
import java.io.InputStream;

/** The unpacked bytes of one entry of a file. */
class ZipUnpacked extends InflaterInputStream {
  private final long size;
  private boolean ended;

  ZipUnpacked(InputStream in, long size) {
    super(in, new Inflater(true), 4096);
    own = true;
    this.size = size;
  }

  protected void fill() throws IOException {
    if (ended) throw new java.io.EOFException("Unexpected end of ZLIB input stream");
    len = in.read(buf, 0, buf.length);
    if (len == -1) {
      /* A raw stream needs one byte more at its end. */
      buf[0] = 0;
      len = 1;
      ended = true;
    }
    inf.setInput(buf, 0, len);
  }

  public int available() throws IOException {
    long left = size - inf.getBytesWritten();
    return left > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) left;
  }
}
