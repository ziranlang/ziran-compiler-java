package java.util.zip;

import java.io.IOException;
import java.io.OutputStream;

public class GZIPOutputStream extends DeflaterOutputStream {
  protected CRC32 crc = new CRC32();

  public GZIPOutputStream(OutputStream out, int size, boolean syncFlush) throws IOException {
    super(out, new Deflater(Deflater.DEFAULT_COMPRESSION, true), size, syncFlush);
    own = true;
    out.write(new byte[] {31, -117, 8, 0, 0, 0, 0, 0, 0, -1}, 0, 10);
  }

  public GZIPOutputStream(OutputStream out, int size) throws IOException {
    this(out, size, false);
  }

  public GZIPOutputStream(OutputStream out, boolean syncFlush) throws IOException {
    this(out, 512, syncFlush);
  }

  public GZIPOutputStream(OutputStream out) throws IOException {
    this(out, 512, false);
  }

  public void write(byte[] data, int start, int count) throws IOException {
    super.write(data, start, count);
    crc.update(data, start, count);
  }

  public void finish() throws IOException {
    if (def.finished()) return;
    super.finish();
    java.io.ByteArrayOutputStream end = new java.io.ByteArrayOutputStream();
    ZipBytes.put(end, crc.getValue(), 4);
    ZipBytes.put(end, def.getBytesRead() % 4294967296L, 4);
    out.write(end.toByteArray(), 0, 8);
  }
}
