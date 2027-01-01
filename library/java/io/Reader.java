package java.io;

import java.nio.CharBuffer;

public abstract class Reader implements Closeable {
  protected Object lock;

  protected Reader() {
    lock = this;
  }

  protected Reader(Object lock) {
    if (lock == null) throw new NullPointerException();
    this.lock = lock;
  }

  public static Reader nullReader() {
    return new EmptyReader();
  }

  public int read(CharBuffer target) throws IOException {
    char[] part = new char[target.remaining()];
    int read = read(part, 0, part.length);
    if (read > 0) target.put(part, 0, read);
    return read;
  }

  public int read() throws IOException {
    char[] one = new char[1];
    return read(one, 0, 1) == -1 ? -1 : one[0];
  }

  public int read(char[] target) throws IOException {
    return read(target, 0, target.length);
  }

  public abstract int read(char[] target, int start, int count) throws IOException;

  public long skip(long count) throws IOException {
    if (count < 0) throw new IllegalArgumentException("skip value is negative");
    char[] passed = new char[(int) Math.min(count, 8192)];
    long left = count;
    while (left > 0) {
      int read = read(passed, 0, (int) Math.min(left, passed.length));
      if (read == -1) break;
      left -= read;
    }
    return count - left;
  }

  public boolean ready() throws IOException {
    return false;
  }

  public boolean markSupported() {
    return false;
  }

  public void mark(int limit) throws IOException {
    throw new IOException("mark() not supported");
  }

  public void reset() throws IOException {
    throw new IOException("reset() not supported");
  }

  public abstract void close() throws IOException;

  public long transferTo(Writer target) throws IOException {
    if (target == null) throw new NullPointerException("out");
    long moved = 0;
    char[] part = new char[8192];
    for (int read = read(part, 0, part.length); read >= 0; read = read(part, 0, part.length)) {
      target.write(part, 0, read);
      moved += read;
    }
    return moved;
  }
}
