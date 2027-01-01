package java.util.zip;

import java.io.ByteArrayInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.SequenceInputStream;

public class GZIPInputStream extends InflaterInputStream {
  public static final int GZIP_MAGIC = 0x8b1f;
  protected CRC32 crc = new CRC32();
  protected boolean eos;
  private boolean closed;
  private int headerSize;

  public GZIPInputStream(InputStream in, int size) throws IOException {
    super(in, in == null ? null : new Inflater(true), size);
    own = true;
    header(in);
  }

  public GZIPInputStream(InputStream in) throws IOException {
    this(in, 512);
  }

  public int read(byte[] target, int start, int count) throws IOException {
    if (closed) throw new IOException("Stream closed");
    for (;;) {
      if (eos) return -1;
      int size = super.read(target, start, count);
      if (size != -1) {
        crc.update(target, start, size);
        return size;
      }
      if (trailer()) eos = true;
    }
  }

  public void close() throws IOException {
    if (closed) return;
    super.close();
    eos = true;
    closed = true;
  }

  private int one(InputStream source) throws IOException {
    int value = source.read();
    if (value == -1) throw new EOFException();
    headerSize++;
    crc.update(value);
    return value;
  }

  private int two(InputStream source) throws IOException {
    int low = one(source);
    return one(source) << 8 | low;
  }

  private void header(InputStream source) throws IOException {
    crc.reset();
    headerSize = 0;
    if (two(source) != GZIP_MAGIC) throw new ZipException("Not in GZIP format");
    if (one(source) != 8) throw new ZipException("Unsupported compression method");
    int flags = one(source);
    for (int i = 0; i < 6; i++) one(source);
    if ((flags & 4) != 0) for (int left = two(source); left > 0; left--) one(source);
    if ((flags & 8) != 0) while (one(source) != 0) ;
    if ((flags & 16) != 0) while (one(source) != 0) ;
    if ((flags & 2) != 0) {
      int sum = (int) (crc.getValue() % 65536);
      if (two(source) != sum) throw new ZipException("Corrupt GZIP header");
    }
    crc.reset();
  }

  /** Checks the end of one member and starts the next, if there is one. */
  private boolean trailer() throws IOException {
    int left = inf.getRemaining();
    long sum = crc.getValue(), size = inf.getBytesWritten() % 4294967296L;
    InputStream source = left > 0 ? new SequenceInputStream(new ByteArrayInputStream(buf, len - left, left), in) : in;
    if (four(source) != sum || four(source) != size) throw new ZipException("Corrupt GZIP trailer");
    if (in.available() <= 0 && left <= 26) return true;
    try {
      header(source);
    } catch (IOException error) {
      return true;
    }
    int used = 8 + headerSize;
    inf.reset();
    if (left > used) inf.setInput(buf, len - left + used, left - used);
    return false;
  }

  private long four(InputStream source) throws IOException {
    long low = two(source);
    return two(source) * 65536L + low;
  }
}
