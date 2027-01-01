package java.io;

public class CharArrayReader extends Reader {
  protected char[] buf;
  protected int pos, markedPos, count;

  public CharArrayReader(char[] data) {
    buf = data;
    count = data.length;
  }

  public CharArrayReader(char[] data, int start, int size) {
    if (start < 0 || start > data.length || size < 0 || start + size < 0) throw new IllegalArgumentException();
    buf = data;
    pos = start;
    count = Math.min(start + size, data.length);
    markedPos = start;
  }

  private void open() throws IOException {
    if (buf == null) throw new IOException("Stream closed");
  }

  public int read() throws IOException {
    open();
    return pos >= count ? -1 : buf[pos++];
  }

  public int read(char[] target, int start, int size) throws IOException {
    open();
    Ranges.check(start, size, target.length);
    if (pos >= count) return -1;
    int part = Math.min(count - pos, size);
    if (part <= 0) return 0;
    System.arraycopy(buf, pos, target, start, part);
    pos += part;
    return part;
  }

  public long skip(long size) throws IOException {
    open();
    long part = Math.min(count - pos, size);
    if (part < 0) return 0;
    pos += (int) part;
    return part;
  }

  public boolean ready() throws IOException {
    open();
    return count - pos > 0;
  }

  public boolean markSupported() {
    return true;
  }

  public void mark(int limit) throws IOException {
    open();
    markedPos = pos;
  }

  public void reset() throws IOException {
    open();
    pos = markedPos;
  }

  public void close() {
    buf = null;
  }
}
