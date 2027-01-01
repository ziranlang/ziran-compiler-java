package java.util.zip;

import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

public class ZipEntry implements ZipConstants, Cloneable {
  public static final int STORED = 0, DEFLATED = 8;
  /** The date of DOS for everything before 1980. */
  private static final double BEFORE = 33 * 65536;

  String name, comment;
  /** The date of DOS, or -1. REST are the milliseconds below its two seconds. */
  double date = -1;
  int rest;
  FileTime modified, accessed, created;
  long crc = -1, size = -1, packed = -1;
  boolean packedSet;
  int method = -1, flags;
  byte[] extra;
  /** Where the entry is in the file, for ZipFile. */
  long place;

  private static native double zipDosTime(double time);

  private static native double zipJavaTime(double date);

  private static native double zipOffset(double seconds);

  private static native double zipInstant(double clock);

  public ZipEntry(String name) {
    if (name == null) throw new NullPointerException("name");
    if (name.length() > 65535) throw new IllegalArgumentException("entry name too long");
    this.name = name;
  }

  public ZipEntry(ZipEntry other) {
    if (other == null) throw new NullPointerException("entry");
    take(other);
  }

  private void take(ZipEntry other) {
    name = other.name;
    comment = other.comment;
    date = other.date;
    rest = other.rest;
    modified = other.modified;
    accessed = other.accessed;
    created = other.created;
    crc = other.crc;
    size = other.size;
    packed = other.packed;
    packedSet = other.packedSet;
    method = other.method;
    flags = other.flags;
    extra = other.extra;
    place = other.place;
  }

  public String getName() {
    return name;
  }

  private void date(double time) {
    double found = zipDosTime(time);
    date = found == 0 ? BEFORE : found;
    rest = found == 0 ? 0 : (int) (time % 2000);
  }

  public void setTime(long time) {
    date(time);
    modified = date != BEFORE && time <= 4036608000000L ? null : FileTime.fromMillis(time);
  }

  public long getTime() {
    if (modified != null) return modified.toMillis();
    return date == -1 ? -1 : (long) zipJavaTime(date) + rest;
  }

  public void setTimeLocal(LocalDateTime time) {
    int year = time.getYear() - 1980;
    if (year < 0) {
      date = BEFORE;
      rest = 0;
    } else {
      date = (year & 127) * 33554432.0 + time.getMonthValue() * 2097152 + time.getDayOfMonth() * 65536 + time.getHour() * 2048 + time.getMinute() * 32 + time.getSecond() / 2;
      rest = time.getSecond() % 2 * 1000 + time.getNano() / 1000000;
    }
    modified = year >= 0 && year <= 127 ? null : FileTime.from(Instant.ofEpochSecond((long) zipInstant(time.toEpochSecond(ZoneOffset.UTC)), time.getNano()));
  }

  public LocalDateTime getTimeLocal() {
    if (modified != null) {
      Instant at = modified.toInstant();
      return LocalDateTime.ofEpochSecond(at.getEpochSecond() + (long) zipOffset(at.getEpochSecond()), at.getNano(), ZoneOffset.UTC);
    }
    int day = date == -1 ? -1 : (int) Math.floor(date / 65536), time = date == -1 ? -1 : (int) (date % 65536);
    return LocalDateTime.of((day >> 9 & 127) + 1980, day >> 5 & 15, day & 31, time >> 11 & 31, time >> 5 & 63, (time << 1 & 62) + rest / 1000, rest % 1000 * 1000000);
  }

  public ZipEntry setLastModifiedTime(FileTime time) {
    if (time == null) throw new NullPointerException("lastModifiedTime");
    modified = time;
    date(time.toMillis());
    return this;
  }

  public FileTime getLastModifiedTime() {
    if (modified != null) return modified;
    return date == -1 ? null : FileTime.fromMillis(getTime());
  }

  public ZipEntry setLastAccessTime(FileTime time) {
    if (time == null) throw new NullPointerException("lastAccessTime");
    accessed = time;
    return this;
  }

  public FileTime getLastAccessTime() {
    return accessed;
  }

  public ZipEntry setCreationTime(FileTime time) {
    if (time == null) throw new NullPointerException("creationTime");
    created = time;
    return this;
  }

  public FileTime getCreationTime() {
    return created;
  }

  public void setSize(long size) {
    if (size < 0) throw new IllegalArgumentException("invalid entry size");
    this.size = size;
  }

  public long getSize() {
    return size;
  }

  public long getCompressedSize() {
    return packed;
  }

  public void setCompressedSize(long size) {
    packed = size;
    packedSet = true;
  }

  public void setCrc(long crc) {
    if (crc < 0 || crc > 4294967295L) throw new IllegalArgumentException("invalid entry crc-32");
    this.crc = crc;
  }

  public long getCrc() {
    return crc;
  }

  public void setMethod(int method) {
    if (method != STORED && method != DEFLATED) throw new IllegalArgumentException("invalid compression method");
    this.method = method;
  }

  public int getMethod() {
    return method;
  }

  /** Takes the extra data. The times in it count too. */
  void takeExtra(byte[] data, boolean local) {
    if (data != null) {
      if (data.length > 65535) throw new IllegalArgumentException("invalid extra field length");
      for (int at = 0; at + 4 < data.length; ) {
        int tag = ZipBytes.two(data, at), count = ZipBytes.two(data, at + 2);
        at += 4;
        if (at + count > data.length) break;
        if (tag == 0x5455) unixTimes(data, at, count, local);
        else if (tag == 10 && count >= 32 && ZipBytes.two(data, at + 4) == 1 && ZipBytes.two(data, at + 6) == 24) {
          modified = windows(data, at + 8, modified);
          accessed = windows(data, at + 16, accessed);
          created = windows(data, at + 24, created);
        }
        at += count;
      }
    }
    extra = data;
  }

  private void unixTimes(byte[] data, int at, int count, boolean local) {
    int which = data[at], end = at + count;
    at++;
    if ((which & 1) != 0 && at + 4 <= end) {
      modified = unix(data, at);
      at += 4;
    }
    if (!local) return;
    if ((which & 2) != 0 && at + 4 <= end) {
      accessed = unix(data, at);
      at += 4;
    }
    if ((which & 4) != 0 && at + 4 <= end) created = unix(data, at);
  }

  private static FileTime unix(byte[] data, int at) {
    return FileTime.fromMillis((int) ZipBytes.four(data, at) * 1000L);
  }

  /** Parts of 100 nanoseconds since 1601, or nothing for zero. */
  private static FileTime windows(byte[] data, int at, FileTime before) {
    long low = ZipBytes.four(data, at), high = ZipBytes.four(data, at + 4);
    if (low == 0 && high == 0) return before;
    /* 2^32 of them are 429 seconds and 4967296 parts. */
    long parts = high * 4967296 + low;
    return FileTime.from(Instant.ofEpochSecond(high * 429 + parts / 10000000 - 11644473600L, parts % 10000000 * 100));
  }

  public void setExtra(byte[] extra) {
    takeExtra(extra, true);
  }

  public byte[] getExtra() {
    return extra;
  }

  public void setComment(String comment) {
    this.comment = comment;
  }

  public String getComment() {
    return comment;
  }

  public boolean isDirectory() {
    return name.endsWith("/");
  }

  public String toString() {
    return getName();
  }

  public int hashCode() {
    return name.hashCode();
  }

  public Object clone() {
    ZipEntry copy = new ZipEntry(this);
    copy.extra = extra == null ? null : extra.clone();
    return copy;
  }
}
