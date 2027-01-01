package java.io;

@Deprecated
public class LineNumberInputStream extends FilterInputStream {
  int pushBack = -1, lineNumber, markLineNumber, markPushBack = -1;

  public LineNumberInputStream(InputStream in) {
    super(in);
  }

  public int read() throws IOException {
    int c = pushBack;
    if (c != -1) pushBack = -1;
    else c = in.read();
    if (c == '\r') {
      pushBack = in.read();
      if (pushBack == '\n') pushBack = -1;
      lineNumber++;
      return '\n';
    }
    if (c == '\n') lineNumber++;
    return c;
  }

  public int read(byte[] target, int start, int count) throws IOException {
    if (target == null) throw new NullPointerException();
    if (start < 0 || start > target.length || count < 0 || start + count > target.length || start + count < 0)
      throw new IndexOutOfBoundsException();
    if (count == 0) return 0;
    int c = read();
    if (c == -1) return -1;
    target[start] = (byte) c;
    int i = 1;
    for (; i < count; i++) {
      c = read();
      if (c == -1) break;
      target[start + i] = (byte) c;
    }
    return i;
  }

  public long skip(long count) throws IOException {
    long left = count;
    if (count <= 0) return 0;
    while (left > 0 && read() >= 0) left--;
    return count - left;
  }

  public void setLineNumber(int line) {
    lineNumber = line;
  }

  public int getLineNumber() {
    return lineNumber;
  }

  public int available() throws IOException {
    return pushBack == -1 ? super.available() / 2 : super.available() / 2 + 1;
  }

  public void mark(int limit) {
    markLineNumber = lineNumber;
    markPushBack = pushBack;
    in.mark(limit);
  }

  public void reset() throws IOException {
    lineNumber = markLineNumber;
    pushBack = markPushBack;
    in.reset();
  }
}
