package java.io;

public abstract class FilterReader extends Reader {
  protected Reader in;

  protected FilterReader(Reader in) {
    super(in);
    this.in = in;
  }

  public int read() throws IOException {
    return in.read();
  }

  public int read(char[] target, int start, int count) throws IOException {
    return in.read(target, start, count);
  }

  public long skip(long count) throws IOException {
    return in.skip(count);
  }

  public boolean ready() throws IOException {
    return in.ready();
  }

  public boolean markSupported() {
    return in.markSupported();
  }

  public void mark(int limit) throws IOException {
    in.mark(limit);
  }

  public void reset() throws IOException {
    in.reset();
  }

  public void close() throws IOException {
    in.close();
  }
}
