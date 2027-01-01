package java.io;

public class LineNumberReader extends BufferedReader {
  private static final int NONE = 0, UNIT = 1, LINE = 2, END = 3;
  private int line, marked, last = NONE;
  private boolean skip, markedSkip;

  public LineNumberReader(Reader in) {
    super(in);
  }

  public LineNumberReader(Reader in, int size) {
    super(in, size);
  }

  public void setLineNumber(int line) {
    this.line = line;
  }

  public int getLineNumber() {
    return line;
  }

  public int read() throws IOException {
    int c = super.read();
    if (skip) {
      if (c == '\n') c = super.read();
      skip = false;
    }
    if (c == '\r' || c == '\n') {
      skip = c == '\r';
      line++;
      last = LINE;
      return '\n';
    }
    if (c == -1) {
      if (last == UNIT) line++;
      last = END;
    } else last = UNIT;
    return c;
  }

  public int read(char[] target, int start, int count) throws IOException {
    int read = super.read(target, start, count);
    if (read == -1) {
      if (last == UNIT) line++;
      last = END;
      return -1;
    }
    for (int i = start; i < start + read; i++) {
      char c = target[i];
      if (skip) {
        skip = false;
        if (c == '\n') continue;
      }
      if (c == '\r') skip = true;
      if (c == '\r' || c == '\n') line++;
    }
    if (read > 0) {
      char c = target[start + read - 1];
      last = c == '\r' || c == '\n' ? LINE : UNIT;
    }
    return read;
  }

  public String readLine() throws IOException {
    boolean[] ended = new boolean[1];
    String text = line(skip, ended);
    skip = false;
    if (text != null) {
      if (!ended[0] && last == END) return text;
      line++;
      last = ended[0] ? LINE : END;
    } else {
      if (last == UNIT) line++;
      last = END;
    }
    return text;
  }

  public long skip(long count) throws IOException {
    if (count < 0) throw new IllegalArgumentException("skip() value is negative");
    char[] passed = new char[(int) Math.min(count, 8192)];
    long left = count;
    while (left > 0) {
      int read = read(passed, 0, (int) Math.min(left, passed.length));
      if (read == -1) break;
      left -= read;
    }
    return count - left;
  }

  public void mark(int limit) throws IOException {
    if (skip) limit++;
    super.mark(limit);
    marked = line;
    markedSkip = skip;
  }

  public void reset() throws IOException {
    super.reset();
    line = marked;
    skip = markedSkip;
  }
}
