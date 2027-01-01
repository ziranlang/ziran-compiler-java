package java.io;

public class PushbackReader extends FilterReader {
  private char[] units;
  private int at;

  public PushbackReader(Reader in) {
    this(in, 1);
  }

  public PushbackReader(Reader in, int size) {
    super(in);
    if (size <= 0) throw new IllegalArgumentException("size <= 0");
    units = new char[size];
    at = size;
  }

  private void open() throws IOException {
    if (units == null) throw new IOException("Stream closed");
  }

  public int read() throws IOException {
    open();
    return at < units.length ? units[at++] : super.read();
  }

  public int read(char[] target, int start, int count) throws IOException {
    open();
    Ranges.check(start, count, target.length);
    if (count == 0) return 0;
    int ready = units.length - at;
    if (ready > 0) {
      if (count < ready) ready = count;
      System.arraycopy(units, at, target, start, ready);
      at += ready;
      start += ready;
      count -= ready;
    }
    if (count > 0) {
      int read = super.read(target, start, count);
      return read == -1 ? (ready == 0 ? -1 : ready) : ready + read;
    }
    return ready;
  }

  public void unread(int unit) throws IOException {
    open();
    if (at == 0) throw new IOException("Pushback buffer overflow");
    units[--at] = (char) unit;
  }

  public void unread(char[] data, int start, int count) throws IOException {
    open();
    if (count > at) throw new IOException("Pushback buffer overflow");
    at -= count;
    System.arraycopy(data, start, units, at, count);
  }

  public void unread(char[] data) throws IOException {
    unread(data, 0, data.length);
  }

  public boolean ready() throws IOException {
    open();
    return at < units.length || super.ready();
  }

  public void mark(int limit) throws IOException {
    throw new IOException("mark/reset not supported");
  }

  public void reset() throws IOException {
    throw new IOException("mark/reset not supported");
  }

  public boolean markSupported() {
    return false;
  }

  public void close() throws IOException {
    super.close();
    units = null;
  }

  public long skip(long count) throws IOException {
    if (count < 0) throw new IllegalArgumentException("skip value is negative");
    open();
    int ready = units.length - at;
    if (ready > 0) {
      if (count <= ready) {
        at += (int) count;
        return count;
      }
      at = units.length;
      count -= ready;
    }
    return ready + super.skip(count);
  }
}
