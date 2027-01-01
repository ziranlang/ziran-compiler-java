package java.io;

public abstract class FilterWriter extends Writer {
  protected Writer out;

  protected FilterWriter(Writer out) {
    super(out);
    this.out = out;
  }

  public void write(int unit) throws IOException {
    out.write(unit);
  }

  public void write(char[] data, int start, int count) throws IOException {
    out.write(data, start, count);
  }

  public void write(String text, int start, int count) throws IOException {
    out.write(text, start, count);
  }

  public void flush() throws IOException {
    out.flush();
  }

  public void close() throws IOException {
    out.close();
  }
}
