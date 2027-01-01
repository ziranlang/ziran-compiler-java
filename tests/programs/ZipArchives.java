import java.io.*;
import java.nio.charset.*;
import java.nio.file.attribute.FileTime;
import java.time.LocalDateTime;
import java.util.*;
import java.util.zip.*;

public class ZipArchives {
  static void t(String name, java.util.concurrent.Callable<Object> c) {
    try {
      System.out.println(name + ": " + c.call());
    } catch (Throwable e) {
      System.out.println(name + ": " + e);
    }
  }
  static String hex(byte[] b) {
    StringBuilder s = new StringBuilder();
    for (byte x : b)
      s.append(String.format("%02x", x));
    return s.toString();
  }
  public static void main(String[] args) throws Exception {
    byte[] data = new byte[5000];
    for (int i = 0; i < data.length; i++)
      data[i] = (byte) (i * i / 7 % 23 + 60);
    for (Checksum c : new Checksum[] {new CRC32(), new CRC32C(), new Adler32()}) {
      c.update(data);
      c.update(7);
      c.update(data, 3, 50);
      System.out.println(c.getClass().getSimpleName() + " " + c.getValue());
      t("range", () -> {
        c.update(data, 4999, 2);
        return "x";
      });
      c.reset();
      System.out.println(c.getValue());
    }
    Deflater d = new Deflater();
    d.setInput(data);
    d.finish();
    byte[] out = new byte[3000];
    int n = 0;
    while (!d.finished())
      n += d.deflate(out, n, 100);
    System.out.println("in " + d.getTotalIn() + " out ok " + (n == d.getTotalOut())
        + " " + d.getAdler() + " " + d.finished() + " " + d.needsInput());
    Inflater f = new Inflater();
    f.setInput(out, 0, n);
    byte[] back = new byte[6000];
    int m = 0;
    while (!f.finished()) {
      int k = f.inflate(back, m, 77);
      m += k;
      if (k == 0 && f.needsInput())
        break;
    }
    System.out.println(m + " " + Arrays.equals(data, Arrays.copyOf(back, m)) + " "
        + f.getTotalOut() + " " + f.getRemaining() + " " + f.getAdler());
    f.reset();
    f.setInput(new byte[] {1, 2, 3, 4, 5});
    t("bad", () -> f.inflate(back));
    f.end();
    t("ended", () -> f.inflate(back));
    d.end();
    t("ended d", () -> d.deflate(out));
    t("level", () -> new Deflater(12));
    Deflater s = new Deflater(9, true);
    s.setInput("hello hello hello hello".getBytes());
    int first = s.deflate(out, 0, out.length, Deflater.SYNC_FLUSH);
    System.out.println("sync " + (first > 0) + " " + s.getBytesRead());
    s.setInput(" and more hello".getBytes());
    s.finish();
    int second = s.deflate(out, first, out.length - first);
    Inflater r = new Inflater(true);
    r.setInput(out, 0, first + second);
    int got = r.inflate(back);
    System.out.println(new String(back, 0, got) + " " + r.finished());
    Deflater dd = new Deflater();
    dd.setDictionary("hello world".getBytes());
    dd.setInput("hello world hello".getBytes());
    dd.finish();
    n = dd.deflate(out);
    Inflater di = new Inflater();
    di.setInput(out, 0, n);
    System.out.println(
        di.inflate(back) + " " + di.needsDictionary() + " " + di.getAdler());
    di.setDictionary("hello world".getBytes());
    got = di.inflate(back);
    System.out.println(new String(back, 0, got));

    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (GZIPOutputStream g = new GZIPOutputStream(bytes)) {
      g.write(data);
      g.write(65);
    }
    byte[] gz = bytes.toByteArray();
    System.out.println(hex(Arrays.copyOf(gz, 10)));
    bytes.write(gz);
    try (GZIPInputStream g =
             new GZIPInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
      System.out.println(
          g.readAllBytes().length + " " + g.available() + " " + g.read());
    }
    t("gz", () -> new GZIPInputStream(new ByteArrayInputStream(new byte[20])));
    t("gz2", () -> new GZIPInputStream(new ByteArrayInputStream(new byte[2])));
    byte[] broken = gz.clone();
    broken[gz.length - 6]++;
    t("gz3",
        ()
            -> new GZIPInputStream(new ByteArrayInputStream(broken))
                .readAllBytes()
                .length);
    byte[] half = Arrays.copyOf(gz, gz.length / 2);
    t("gz4",
        ()
            -> new GZIPInputStream(new ByteArrayInputStream(half))
                .readAllBytes()
                .length);

    bytes = new ByteArrayOutputStream();
    InflaterOutputStream io = new InflaterOutputStream(bytes);
    ByteArrayOutputStream pk = new ByteArrayOutputStream();
    DeflaterOutputStream dos = new DeflaterOutputStream(pk);
    dos.write(data);
    dos.close();
    io.write(pk.toByteArray());
    io.close();
    System.out.println(Arrays.equals(data, bytes.toByteArray()));
    DeflaterInputStream dis = new DeflaterInputStream(new ByteArrayInputStream(data));
    System.out.println(new InflaterInputStream(dis).readAllBytes().length);
    t("write after", () -> {
      dos.write(1);
      return 1;
    });

    File file = File.createTempFile("z1x", ".zip");
    try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(file))) {
      z.setComment("all of it");
      ZipEntry e = new ZipEntry("a/ä.txt");
      e.setTime(1700000000123L);
      e.setComment("first");
      e.setExtra(new byte[] {42, 0, 1, 0, 9});
      z.putNextEntry(e);
      z.write("content".getBytes());
      z.closeEntry();
      System.out.println(e.getSize() + " " + e.getCompressedSize() + " " + e.getCrc()
          + " " + e.getTime() + " " + e.getMethod());
      z.putNextEntry(new ZipEntry("dir/"));
      z.closeEntry();
      ZipEntry q = new ZipEntry("plain");
      q.setMethod(ZipEntry.STORED);
      q.setSize(3);
      CRC32 c = new CRC32();
      c.update(new byte[] {1, 2, 3});
      q.setCrc(c.getValue());
      q.setLastModifiedTime(FileTime.fromMillis(1600000001000L));
      q.setCreationTime(FileTime.fromMillis(1500000001000L));
      z.putNextEntry(q);
      z.write(new byte[] {1, 2, 3});
      z.closeEntry();
      t("twice", () -> {
        z.putNextEntry(new ZipEntry("plain"));
        return 1;
      });
      t("none", () -> {
        z.write(new byte[1]);
        return 1;
      });
      ZipEntry w = new ZipEntry("w");
      w.setMethod(0);
      t("stored", () -> {
        z.putNextEntry(w);
        return 1;
      });
      z.putNextEntry(new ZipEntry("big"));
      z.write(data);
      z.closeEntry();
    }
    try (ZipFile z = new ZipFile(file)) {
      System.out.println(
          z.size() + " " + z.getComment() + " " + z.getName().equals(file.getPath()));
      for (Enumeration<? extends ZipEntry> all = z.entries(); all.hasMoreElements();) {
        ZipEntry e = all.nextElement();
        System.out.println(e + " " + e.isDirectory() + " " + e.getSize() + " "
            + e.getMethod() + " " + e.getComment() + " "
            + (e.getExtra() == null ? "-" : hex(e.getExtra())) + " "
            + e.getCreationTime() + " " + z.getInputStream(e).readAllBytes().length);
      }
      System.out.println(z.getEntry("dir") + " " + z.getEntry("none") + " "
          + z.getEntry("a/ä.txt").getTime() + " "
          + z.getEntry("plain").getLastModifiedTime());
      InputStream in = z.getInputStream(z.getEntry("big"));
      System.out.println(
          in.available() + " " + in.skip(10) + " " + in.read() + " " + in.available());
      System.out.println(z.stream().map(ZipEntry::getName).toList());
      z.close();
      t("closed", () -> z.size());
    }
    try (ZipInputStream z = new ZipInputStream(new FileInputStream(file))) {
      ZipEntry e;
      while ((e = z.getNextEntry()) != null) {
        System.out.print(
            e.getName() + " " + e.getSize() + " " + e.getTime() % 1000 + " ");
        byte[] all = z.readAllBytes();
        System.out.println(all.length + " " + e.getSize() + " " + z.available() + " "
            + e.getCreationTime());
      }
    }
    file.delete();
    t("missing", () -> new ZipFile("/nope/none.zip"));
    File empty = File.createTempFile("z1x", ".zip");
    t("empty", () -> {
      try {
        return new ZipFile(empty);
      } catch (ZipException e) {
        return e.getMessage();
      }
    });
    Files2.write(empty);
    t("garbage", () -> new ZipFile(empty));
    empty.delete();
    ZipEntry e = new ZipEntry("x");
    System.out.println(e.getTime() + " " + e.getSize() + " " + e.getCrc() + " "
        + e.getMethod() + " " + e.getLastModifiedTime());
    e.setTimeLocal(LocalDateTime.of(2024, 2, 29, 13, 15, 17, 5000000));
    System.out.println(e.getTimeLocal() + " " + e.getTime() % 100000 + " "
        + e.getLastModifiedTime().toMillis() % 100000);
    e.setTimeLocal(LocalDateTime.of(1960, 2, 28, 13, 15, 17));
    System.out.println(e.getTimeLocal());
    e.setTime(0);
    System.out.println(e.getTime());
    t("size", () -> {
      e.setSize(-1);
      return 1;
    });
    t("crc", () -> {
      e.setCrc(-1);
      return 1;
    });
    t("method", () -> {
      e.setMethod(3);
      return 1;
    });
    t("extra", () -> {
      e.setExtra(new byte[70000]);
      return 1;
    });
    t("null", () -> new ZipEntry((String) null));
    t("long", () -> new ZipEntry("x".repeat(70000)));
    System.out.println(
        ZipEntry.DEFLATED + " " + ZipFile.LOCSIG + " " + ZipInputStream.CENHDR);
  }
}
class Files2 {
  static void write(File f) throws IOException {
    try (FileOutputStream o = new FileOutputStream(f)) {
      o.write(new byte[100]);
    }
  }
}
