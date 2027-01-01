package java.io;

@Deprecated
public class StringBufferInputStream extends InputStream {
  protected String buffer;
  protected int pos, count;

  public StringBufferInputStream(String text) {
    buffer = text;
    count = text.length();
  }

  public int read() {
    return pos < count ? buffer.charAt(pos++) & 255 : -1;
  }

  public int read(byte[] target, int start, int size) {
    if (target == null) throw new NullPointerException();
    if (start < 0 || start > target.length || size < 0 || start + size > target.length || start + size < 0)
      throw new IndexOutOfBoundsException();
    if (pos >= count) return -1;
    int part = Math.min(count - pos, size);
    for (int i = 0; i < part; i++) target[start + i] = (byte) buffer.charAt(pos + i);
    pos += Math.max(0, part);
    return Math.max(0, part);
  }

  public long skip(long size) {
    if (size < 0) return 0;
    int part = (int) Math.min(size, count - pos);
    pos += part;
    return part;
  }

  public int available() {
    return count - pos;
  }

  public void reset() {
    pos = 0;
  }
}
