package java.util.zip;

import java.io.Closeable;
import java.io.EOFException;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.NoSuchFileException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;

public class ZipFile implements ZipConstants, Closeable {
  public static final int OPEN_READ = 1, OPEN_DELETE = 4;
  private final String name;
  private final Charset charset;
  private final Map<String, ZipEntry> entries = new LinkedHashMap<>();
  private RandomAccessFile file;
  private String comment;
  /** Where the archive begins, when something stands before it. */
  private long base;

  public ZipFile(String name) throws IOException {
    this(new File(name), OPEN_READ);
  }

  public ZipFile(String name, Charset charset) throws IOException {
    this(new File(name), OPEN_READ, charset);
  }

  public ZipFile(File file) throws IOException {
    this(file, OPEN_READ);
  }

  public ZipFile(File file, Charset charset) throws IOException {
    this(file, OPEN_READ, charset);
  }

  public ZipFile(File file, int mode) throws IOException {
    this(file, mode, StandardCharsets.UTF_8);
  }

  public ZipFile(File file, int mode, Charset charset) throws IOException {
    if ((mode & OPEN_READ) == 0 || (mode & ~(OPEN_READ | OPEN_DELETE)) != 0) throw new IllegalArgumentException("Illegal mode: 0x" + Integer.toHexString(mode));
    if (charset == null) throw new NullPointerException("charset");
    name = file.getPath();
    this.charset = charset;
    if (!file.exists()) throw new NoSuchFileException(name);
    this.file = new RandomAccessFile(file, "r");
    try {
      readDirectory();
    } catch (IOException error) {
      this.file.close();
      throw error;
    }
    if ((mode & OPEN_DELETE) != 0) file.delete();
  }

  /** A program's entry for what the directory says. */
  ZipEntry entry(String name) {
    return new ZipEntry(name);
  }

  private void readDirectory() throws IOException {
    long length = file.length();
    if (length == 0) throw new ZipException("zip file is empty");
    int tail = (int) Math.min(length, 65535 + ENDHDR);
    byte[] data = new byte[tail];
    file.seek(length - tail);
    file.readFully(data);
    int end = tail - ENDHDR;
    while (end >= 0 && !(ZipBytes.four(data, end) == ENDSIG && end + ENDHDR + ZipBytes.two(data, end + ENDCOM) == tail)) end--;
    if (end < 0) throw new ZipException("zip END header not found");
    int noted = ZipBytes.two(data, end + ENDCOM);
    if (noted > 0) comment = ZipBytes.text(data, end + ENDHDR, noted, charset);
    long size = ZipBytes.four(data, end + ENDSIZ), at = length - tail + end - size;
    if (at < 0) throw new ZipException("invalid END header (bad central directory size)");
    base = at - ZipBytes.four(data, end + ENDOFF);
    if (base < 0) throw new ZipException("invalid END header (bad central directory offset)");
    byte[] rows = new byte[(int) size];
    file.seek(at);
    file.readFully(rows);
    for (int row = 0; row + CENHDR <= rows.length; ) {
      if (ZipBytes.four(rows, row) != CENSIG) throw new ZipException("invalid CEN header (bad signature)");
      int flags = ZipBytes.two(rows, row + CENFLG), named = ZipBytes.two(rows, row + CENNAM);
      int extra = ZipBytes.two(rows, row + CENEXT), said = ZipBytes.two(rows, row + CENCOM);
      if ((flags & 1) != 0) throw new ZipException("invalid CEN header (encrypted entry)");
      int part = row + CENHDR;
      if (part + named + extra + said > rows.length) throw new ZipException("invalid CEN header (bad header size)");
      Charset texts = (flags & 2048) != 0 ? StandardCharsets.UTF_8 : charset;
      ZipEntry entry = entry(ZipBytes.text(rows, part, named, texts));
      entry.flags = flags;
      entry.method = ZipBytes.two(rows, row + CENHOW);
      entry.date = ZipBytes.four(rows, row + CENTIM);
      entry.crc = ZipBytes.four(rows, row + CENCRC);
      entry.packed = ZipBytes.four(rows, row + CENSIZ);
      entry.size = ZipBytes.four(rows, row + CENLEN);
      entry.place = ZipBytes.four(rows, row + CENOFF);
      part += named;
      if (extra > 0) entry.takeExtra(java.util.Arrays.copyOfRange(rows, part, part + extra), false);
      if (said > 0) entry.comment = ZipBytes.text(rows, part + extra, said, texts);
      entries.put(entry.name, entry);
      row = part + extra + said;
    }
  }

  private void open() {
    if (file == null) throw new IllegalStateException("zip file closed");
  }

  public String getComment() {
    open();
    return comment;
  }

  private ZipEntry find(String name) {
    ZipEntry found = entries.get(name);
    return found == null && !name.endsWith("/") ? entries.get(name + "/") : found;
  }

  public ZipEntry getEntry(String name) {
    if (name == null) throw new NullPointerException("name");
    open();
    return find(name);
  }

  public InputStream getInputStream(ZipEntry entry) throws IOException {
    if (entry == null) throw new NullPointerException("entry");
    open();
    ZipEntry found = find(entry.name);
    if (found == null) return null;
    byte[] head = new byte[LOCHDR];
    file.seek(base + found.place);
    file.readFully(head);
    if (ZipBytes.four(head, 0) != LOCSIG) throw new ZipException("ZipFile invalid LOC header (bad signature)");
    long start = base + found.place + LOCHDR + ZipBytes.two(head, LOCNAM) + ZipBytes.two(head, LOCEXT);
    InputStream data = new ZipPart(this, start, found.packed);
    if (found.method == ZipEntry.STORED) return data;
    if (found.method != ZipEntry.DEFLATED) throw new ZipException("invalid compression method");
    return new ZipUnpacked(data, found.size);
  }

  int readAt(long place, byte[] target, int start, int count) throws IOException {
    if (file == null) throw new ZipException("ZipFile closed");
    file.seek(place);
    return file.read(target, start, count);
  }

  public String getName() {
    return name;
  }

  public String toString() {
    return name + "@" + Integer.toHexString(System.identityHashCode(this));
  }

  public Enumeration<? extends ZipEntry> entries() {
    open();
    return Collections.enumeration(entries.values());
  }

  public Stream<? extends ZipEntry> stream() {
    open();
    return entries.values().stream();
  }

  public int size() {
    open();
    return entries.size();
  }

  public void close() throws IOException {
    if (file == null) return;
    file.close();
    file = null;
  }
}
