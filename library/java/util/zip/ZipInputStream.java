package java.util.zip;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.PushbackInputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public class ZipInputStream extends InflaterInputStream implements ZipConstants {
  public static final int STORED = ZipEntry.STORED, DEFLATED = ZipEntry.DEFLATED;
  private final CRC32 sum = new CRC32();
  private final Charset charset;
  private final byte[] room = new byte[512];
  private ZipEntry entry;
  private long remaining;
  private boolean closed, entryEnded;

  public ZipInputStream(InputStream in) {
    this(in, StandardCharsets.UTF_8);
  }

  public ZipInputStream(InputStream in, Charset charset) {
    super(new PushbackInputStream(in, 512), new Inflater(true), 512);
    own = true;
    if (in == null) throw new NullPointerException("in is null");
    if (charset == null) throw new NullPointerException("charset is null");
    this.charset = charset;
  }

  private void open() throws IOException {
    if (closed) throw new IOException("Stream closed");
  }

  public ZipEntry getNextEntry() throws IOException {
    open();
    if (entry != null) closeEntry();
    sum.reset();
    inf.reset();
    entry = header();
    if (entry == null) return null;
    if (entry.method == STORED) remaining = entry.size;
    entryEnded = false;
    return entry;
  }

  public void closeEntry() throws IOException {
    open();
    while (read(room, 0, room.length) != -1) ;
    entryEnded = true;
  }

  public int available() throws IOException {
    open();
    return entryEnded ? 0 : 1;
  }

  public int read(byte[] target, int start, int count) throws IOException {
    open();
    if (start < 0 || count < 0 || start > target.length - count) throw new IndexOutOfBoundsException();
    if (count == 0) return 0;
    if (entry == null) return -1;
    int size;
    if (entry.method == DEFLATED) {
      size = super.read(target, start, count);
      if (size == -1) {
        end();
        entryEnded = true;
        entry = null;
      } else sum.update(target, start, size);
      return size;
    }
    if (entry.method != STORED) throw new ZipException("invalid compression method");
    if (remaining <= 0) {
      entryEnded = true;
      entry = null;
      return -1;
    }
    size = in.read(target, start, (int) Math.min(count, remaining));
    if (size == -1) throw new ZipException("unexpected EOF");
    sum.update(target, start, size);
    remaining -= size;
    if (remaining == 0 && entry.crc != sum.getValue()) throw new ZipException(ZipBytes.wrongSum("CRC", entry.crc, sum.getValue()));
    return size;
  }

  public long skip(long count) throws IOException {
    if (count < 0) throw new IllegalArgumentException("negative skip length");
    open();
    int left = (int) Math.min(count, Integer.MAX_VALUE), done = 0;
    while (left > 0) {
      int size = read(room, 0, Math.min(left, room.length));
      if (size == -1) {
        entryEnded = true;
        break;
      }
      done += size;
      left -= size;
    }
    return done;
  }

  public void close() throws IOException {
    if (closed) return;
    super.close();
    closed = true;
  }

  private void fully(byte[] target, int count) throws IOException {
    int done = 0;
    while (done < count) {
      int size = in.read(target, done, count - done);
      if (size == -1) throw new EOFException();
      done += size;
    }
  }

  private ZipEntry header() throws IOException {
    byte[] data = new byte[LOCHDR];
    try {
      fully(data, LOCHDR);
    } catch (EOFException error) {
      return null;
    }
    if (ZipBytes.four(data, 0) != LOCSIG) return null;
    int flags = ZipBytes.two(data, LOCFLG), length = ZipBytes.two(data, LOCNAM);
    byte[] name = new byte[length];
    fully(name, length);
    ZipEntry found = createZipEntry(ZipBytes.text(name, 0, length, (flags & 2048) != 0 ? StandardCharsets.UTF_8 : charset));
    found.flags = flags;
    if ((flags & 1) == 1) throw new ZipException("encrypted ZIP entry not supported");
    found.method = ZipBytes.two(data, LOCHOW);
    found.date = ZipBytes.four(data, LOCTIM);
    if ((flags & 8) == 8) {
      if (found.method != DEFLATED) throw new ZipException("only DEFLATED entries can have EXT descriptor");
    } else {
      found.crc = ZipBytes.four(data, LOCCRC);
      found.packed = ZipBytes.four(data, LOCSIZ);
      found.size = ZipBytes.four(data, LOCLEN);
    }
    length = ZipBytes.two(data, LOCEXT);
    if (length > 0) {
      byte[] extra = new byte[length];
      fully(extra, length);
      found.takeExtra(extra, true);
    }
    return found;
  }

  protected ZipEntry createZipEntry(String name) {
    return new ZipEntry(name);
  }

  /** Checks the entry against what stands after its data. */
  private void end() throws IOException {
    PushbackInputStream source = (PushbackInputStream) in;
    int left = inf.getRemaining();
    if (left > 0) source.unread(buf, len - left, left);
    if ((entry.flags & 8) == 8) {
      fully(room, EXTHDR);
      int at = ZipBytes.four(room, 0) == EXTSIG ? 4 : 0;
      entry.crc = ZipBytes.four(room, at);
      entry.packed = ZipBytes.four(room, at + 4);
      entry.size = ZipBytes.four(room, at + 8);
      if (at == 0) source.unread(room, 12, 4);
    }
    if (entry.size != inf.getBytesWritten()) throw new ZipException(ZipBytes.wrong("size", entry.size, inf.getBytesWritten()));
    if (entry.packed != inf.getBytesRead()) throw new ZipException(ZipBytes.wrong("compressed size", entry.packed, inf.getBytesRead()));
    if (entry.crc != sum.getValue()) throw new ZipException(ZipBytes.wrongSum("CRC", entry.crc, sum.getValue()));
  }
}
