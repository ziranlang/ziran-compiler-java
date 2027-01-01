package java.io;

public class ByteArrayInputStream extends InputStream {
  protected byte[] buf;
  protected int pos, mark, count;

  public ByteArrayInputStream(byte[] data) {
    buf = data;
    count = data.length;
  }

  public ByteArrayInputStream(byte[] data, int start, int size) {
    buf = data;
    pos = start;
    count = Math.min(start + size, data.length);
    mark = start;
  }

  public int read() {
    return pos < count ? buf[pos++] & 255 : -1;
  }

  public int read(byte[] target, int start, int wanted) {
    Ranges.check(start, wanted, target.length);
    if (pos >= count) return -1;
    int part = Math.min(count - pos, wanted);
    if (part <= 0) return 0;
    System.arraycopy(buf, pos, target, start, part);
    pos += part;
    return part;
  }

  public byte[] readAllBytes() {
    byte[] rest = new byte[count - pos];
    System.arraycopy(buf, pos, rest, 0, rest.length);
    pos = count;
    return rest;
  }

  public int readNBytes(byte[] target, int start, int wanted) {
    int read = read(target, start, wanted);
    return read == -1 ? 0 : read;
  }

  public long transferTo(OutputStream target) throws IOException {
    int rest = count - pos;
    if (rest > 0) target.write(buf, pos, rest);
    pos = count;
    return rest;
  }

  public long skip(long wanted) {
    int part = (int) Math.max(0, Math.min(count - pos, wanted));
    pos += part;
    return part;
  }

  public int available() {
    return count - pos;
  }

  public boolean markSupported() {
    return true;
  }

  public void mark(int limit) {
    mark = pos;
  }

  public void reset() {
    pos = mark;
  }

  public void close() throws IOException {}
}
