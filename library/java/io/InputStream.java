package java.io;

public abstract class InputStream implements Closeable {
  public static InputStream nullInputStream() {
    return new EmptyInputStream();
  }

  public abstract int read() throws IOException;

  public int read(byte[] target) throws IOException {
    return read(target, 0, target.length);
  }

  public int read(byte[] target, int start, int count) throws IOException {
    Ranges.check(start, count, target.length);
    if (count == 0) return 0;
    int value = read();
    if (value < 0) return -1;
    target[start] = (byte) value;
    int done = 1;
    try {
      for (; done < count; done++) {
        value = read();
        if (value < 0) break;
        target[start + done] = (byte) value;
      }
    } catch (IOException end) {
      // What was read so far counts. The next call fails again.
    }
    return done;
  }

  public byte[] readAllBytes() throws IOException {
    return readNBytes(Integer.MAX_VALUE);
  }

  public byte[] readNBytes(int count) throws IOException {
    if (count < 0) throw new IllegalArgumentException("len < 0");
    byte[] data = new byte[Math.min(count, 8192)];
    int size = 0;
    while (size < count) {
      if (size == data.length) {
        byte[] more = new byte[(int) Math.min((double) count, data.length * 2.0)];
        System.arraycopy(data, 0, more, 0, size);
        data = more;
      }
      int read = read(data, size, data.length - size);
      if (read < 0) break;
      size += read;
    }
    if (size == data.length) return data;
    byte[] exact = new byte[size];
    System.arraycopy(data, 0, exact, 0, size);
    return exact;
  }

  public int readNBytes(byte[] target, int start, int count) throws IOException {
    Ranges.check(start, count, target.length);
    int done = 0;
    while (done < count) {
      int read = read(target, start + done, count - done);
      if (read < 0) break;
      done += read;
    }
    return done;
  }

  public long skip(long count) throws IOException {
    long left = count;
    if (count <= 0) return 0;
    byte[] passed = new byte[(int) Math.min(2048, left)];
    while (left > 0) {
      int read = read(passed, 0, (int) Math.min(passed.length, left));
      if (read < 0) break;
      left -= read;
    }
    return count - left;
  }

  public void skipNBytes(long count) throws IOException {
    while (count > 0) {
      long skipped = skip(count);
      if (skipped > 0 && skipped <= count) count -= skipped;
      else if (skipped == 0) {
        if (read() < 0) throw new EOFException();
        count--;
      } else throw new IOException("Unable to skip exactly");
    }
  }

  public int available() throws IOException {
    return 0;
  }

  public void close() throws IOException {}

  public void mark(int limit) {}

  public void reset() throws IOException {
    throw new IOException("mark/reset not supported");
  }

  public boolean markSupported() {
    return false;
  }

  public long transferTo(OutputStream target) throws IOException {
    if (target == null) throw new NullPointerException("out");
    long moved = 0;
    byte[] part = new byte[16384];
    for (int read = read(part, 0, part.length); read >= 0; read = read(part, 0, part.length)) {
      target.write(part, 0, read);
      moved += read;
    }
    return moved;
  }
}
