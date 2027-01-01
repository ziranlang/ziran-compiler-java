package java.io;

public class FilterOutputStream extends OutputStream {
  protected OutputStream out;
  private boolean closed;

  public FilterOutputStream(OutputStream out) {
    this.out = out;
  }

  public void write(int value) throws IOException {
    out.write(value);
  }

  public void write(byte[] data) throws IOException {
    write(data, 0, data.length);
  }

  public void write(byte[] data, int start, int count) throws IOException {
    Ranges.check(start, count, data.length);
    for (int i = 0; i < count; i++) write(data[start + i]);
  }

  public void flush() throws IOException {
    out.flush();
  }

  public void close() throws IOException {
    if (closed) return;
    closed = true;
    Throwable failure = null;
    try {
      flush();
    } catch (Throwable error) {
      failure = error;
      throw error;
    } finally {
      if (failure == null) out.close();
      else {
        try {
          out.close();
        } catch (Throwable error) {
          if (error != failure) error.addSuppressed(failure);
          throw error;
        }
      }
    }
  }
}
