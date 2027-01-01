package java.util.zip;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ZipOutputStream extends DeflaterOutputStream implements ZipConstants {
  public static final int STORED = ZipEntry.STORED, DEFLATED = ZipEntry.DEFLATED;
  private final List<ZipEntry> entries = new ArrayList<>();
  private final Set<String> names = new HashSet<>();
  private final CRC32 sum = new CRC32();
  private final Charset charset;
  private ZipEntry current;
  private long written, start;
  private byte[] comment;
  private int method = DEFLATED;
  private boolean finished, closed;

  public ZipOutputStream(OutputStream out) {
    this(out, StandardCharsets.UTF_8);
  }

  public ZipOutputStream(OutputStream out, Charset charset) {
    super(out, new Deflater(Deflater.DEFAULT_COMPRESSION, true));
    if (charset == null) throw new NullPointerException("charset is null");
    this.charset = charset;
    own = true;
  }

  private void open() throws IOException {
    if (closed) throw new IOException("Stream closed");
  }

  public void setComment(String comment) {
    byte[] data = comment == null ? null : ZipBytes.bytes(comment, charset);
    if (data != null && data.length > 65535) throw new IllegalArgumentException("ZIP file comment too long.");
    this.comment = data;
  }

  public void setMethod(int method) {
    if (method != DEFLATED && method != STORED) throw new IllegalArgumentException("invalid compression method");
    this.method = method;
  }

  public void setLevel(int level) {
    if (level < -1 || level > 9) throw new IllegalArgumentException("invalid compression level");
    def.setLevel(level);
  }

  public void putNextEntry(ZipEntry entry) throws IOException {
    open();
    if (current != null) closeEntry();
    if (entry.date == -1) entry.setTime(System.currentTimeMillis());
    if (entry.method == -1) entry.method = method;
    entry.flags = 0;
    if (entry.method == DEFLATED) {
      if (entry.size == -1 || entry.packed == -1 || entry.crc == -1 || !entry.packedSet) entry.flags = 8;
    } else if (entry.method == STORED) {
      if (entry.size == -1) entry.size = entry.packed;
      else if (entry.packed == -1) entry.packed = entry.size;
      else if (entry.size != entry.packed) throw new ZipException("STORED entry where compressed != uncompressed size");
      if (entry.size == -1 || entry.crc == -1) throw new ZipException("STORED entry missing size, compressed size, or crc-32");
    } else throw new ZipException("unsupported compression method");
    if (!names.add(entry.name)) throw new ZipException("duplicate entry: " + entry.name);
    if (ZipBytes.utf(charset)) entry.flags |= 2048;
    current = entry;
    entry.place = written;
    entries.add(entry);
    header(entry, false);
    start = written;
  }

  private static void time(ByteArrayOutputStream out, FileTime time) {
    if (time != null) ZipBytes.put(out, Math.floorDiv(time.toMillis(), 1000L) & 0xffffffffL, 4);
  }

  /** The extra data: the times that DOS cannot tell, then what the program gave. */
  private static byte[] extra(ZipEntry entry, boolean central) {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    int which = (entry.modified != null ? 1 : 0) + (entry.accessed != null ? 2 : 0) + (entry.created != null ? 4 : 0);
    if (which != 0) {
      int count = central ? which & 1 : (which & 1) + (which >> 1 & 1) + (which >> 2);
      ZipBytes.put(out, 0x5455, 2);
      ZipBytes.put(out, 1 + 4 * count, 2);
      out.write(which);
      time(out, entry.modified);
      if (!central) {
        time(out, entry.accessed);
        time(out, entry.created);
      }
    }
    byte[] data = entry.extra;
    for (int at = 0; data != null && at + 4 <= data.length; ) {
      int tag = ZipBytes.two(data, at), count = 4 + ZipBytes.two(data, at + 2);
      if (at + count > data.length) break;
      if (tag != 0x5455 && tag != 1) out.write(data, at, count);
      at += count;
    }
    return out.toByteArray();
  }

  private void header(ZipEntry entry, boolean central) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    int version = entry.method == DEFLATED ? 20 : 10;
    byte[] name = ZipBytes.bytes(entry.name, charset), extra = extra(entry, central);
    byte[] comment = central && entry.comment != null ? ZipBytes.bytes(entry.comment, charset) : ZipStreams.NONE;
    boolean later = !central && (entry.flags & 8) != 0;
    ZipBytes.put(out, central ? CENSIG : LOCSIG, 4);
    if (central) ZipBytes.put(out, version, 2);
    ZipBytes.put(out, version, 2);
    ZipBytes.put(out, entry.flags, 2);
    ZipBytes.put(out, entry.method, 2);
    ZipBytes.put(out, (long) entry.date, 4);
    ZipBytes.put(out, later ? 0 : entry.crc, 4);
    ZipBytes.put(out, later ? 0 : entry.packed, 4);
    ZipBytes.put(out, later ? 0 : entry.size, 4);
    ZipBytes.put(out, name.length, 2);
    ZipBytes.put(out, extra.length, 2);
    if (central) {
      int length = Math.min(comment.length, 65535);
      ZipBytes.put(out, length, 2);
      ZipBytes.put(out, 0, 4);
      ZipBytes.put(out, 0, 4);
      ZipBytes.put(out, entry.place, 4);
    }
    out.write(name, 0, name.length);
    out.write(extra, 0, extra.length);
    out.write(comment, 0, Math.min(comment.length, 65535));
    send(out);
  }

  private void send(ByteArrayOutputStream part) throws IOException {
    out.write(part.toByteArray(), 0, part.size());
    written += part.size();
  }

  public void closeEntry() throws IOException {
    open();
    if (current == null) return;
    ZipEntry entry = current;
    if (entry.method == DEFLATED) {
      def.finish();
      while (!def.finished()) deflate();
      if ((entry.flags & 8) == 0) {
        if (entry.size != def.getBytesRead()) throw new ZipException(ZipBytes.wrong("size", entry.size, def.getBytesRead()));
        if (entry.packed != def.getBytesWritten()) throw new ZipException(ZipBytes.wrong("compressed size", entry.packed, def.getBytesWritten()));
        if (entry.crc != sum.getValue()) throw new ZipException(ZipBytes.wrongSum("CRC-32", entry.crc, sum.getValue()));
        written += def.getBytesWritten();
      } else {
        entry.size = def.getBytesRead();
        entry.packed = def.getBytesWritten();
        entry.crc = sum.getValue();
        written += entry.packed;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ZipBytes.put(out, EXTSIG, 4);
        ZipBytes.put(out, entry.crc, 4);
        ZipBytes.put(out, entry.packed, 4);
        ZipBytes.put(out, entry.size, 4);
        send(out);
      }
      def.reset();
    } else {
      if (entry.size != written - start) throw new ZipException(ZipBytes.wrong("size", entry.size, written - start));
      if (entry.crc != sum.getValue()) throw new ZipException(ZipBytes.wrongSum("crc-32", entry.crc, sum.getValue()));
    }
    sum.reset();
    current = null;
  }

  public void write(byte[] data, int from, int count) throws IOException {
    open();
    if (from < 0 || count < 0 || from > data.length - count) throw new IndexOutOfBoundsException();
    if (count == 0) return;
    if (current == null) throw new ZipException("no current ZIP entry");
    if (current.method == DEFLATED) super.write(data, from, count);
    else {
      written += count;
      if (written - start > current.size) throw new ZipException("attempt to write past end of STORED entry");
      out.write(data, from, count);
    }
    sum.update(data, from, count);
  }

  public void finish() throws IOException {
    open();
    if (finished) return;
    if (current != null) closeEntry();
    long from = written;
    for (ZipEntry entry : entries) header(entry, true);
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    int count = Math.min(entries.size(), 65535);
    ZipBytes.put(out, ENDSIG, 4);
    ZipBytes.put(out, 0, 4);
    ZipBytes.put(out, count, 2);
    ZipBytes.put(out, count, 2);
    ZipBytes.put(out, written - from, 4);
    ZipBytes.put(out, from, 4);
    ZipBytes.put(out, comment == null ? 0 : comment.length, 2);
    if (comment != null) out.write(comment, 0, comment.length);
    send(out);
    finished = true;
  }

  public void close() throws IOException {
    if (closed) return;
    finish();
    closed = true;
    def.end();
    out.close();
  }
}
