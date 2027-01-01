package java.io;

public abstract class OutputStream implements Closeable, Flushable {
  public static OutputStream nullOutputStream() {
    return new EmptyOutputStream();
  }

  public abstract void write(int value) throws IOException;

  public void write(byte[] data) throws IOException {
    write(data, 0, data.length);
  }

  public void write(byte[] data, int start, int count) throws IOException {
    Ranges.check(start, count, data.length);
    for (int i = 0; i < count; i++) write(data[start + i]);
  }

  public void flush() throws IOException {}

  public void close() throws IOException {}
}
