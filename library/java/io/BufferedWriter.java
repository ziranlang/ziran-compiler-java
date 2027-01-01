package java.io;

public class BufferedWriter extends Writer {
  private Writer out;
  private char[] units;
  private int count;

  public BufferedWriter(Writer out) {
    this(out, 8192);
  }

  public BufferedWriter(Writer out, int size) {
    super(out);
    if (size <= 0) throw new IllegalArgumentException("Buffer size <= 0");
    this.out = out;
    units = new char[size];
  }

  private void open() throws IOException {
    if (out == null) throw new IOException("Stream closed");
  }

  void flushBuffer() throws IOException {
    open();
    if (count == 0) return;
    out.write(units, 0, count);
    count = 0;
  }

  public void write(int unit) throws IOException {
    open();
    if (count >= units.length) flushBuffer();
    units[count++] = (char) unit;
  }

  public void write(char[] data, int start, int size) throws IOException {
    open();
    Ranges.check(start, size, data.length);
    if (size == 0) return;
    if (size >= units.length) {
      flushBuffer();
      out.write(data, start, size);
      return;
    }
    while (size > 0) {
      int part = Math.min(units.length - count, size);
      System.arraycopy(data, start, units, count, part);
      start += part;
      size -= part;
      count += part;
      if (count >= units.length) flushBuffer();
    }
  }

  public void write(String text, int start, int size) throws IOException {
    open();
    if (size > 0) Ranges.text(start, start + size, text.length());
    for (int i = 0; i < size; i++) {
      units[count++] = text.charAt(start + i);
      if (count >= units.length) flushBuffer();
    }
  }

  public void newLine() throws IOException {
    write("\n");
  }

  public void flush() throws IOException {
    flushBuffer();
    out.flush();
  }

  public void close() throws IOException {
    if (out == null) return;
    Writer target = out;
    try {
      flushBuffer();
    } finally {
      out = null;
      units = null;
      target.close();
    }
  }
}
