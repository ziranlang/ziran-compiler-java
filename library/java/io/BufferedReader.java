package java.io;

import java.util.ArrayList;
import java.util.stream.Stream;

public class BufferedReader extends Reader {
  private static final int UNMARKED = -1, INVALID = -2;
  private Reader in;
  private char[] units;
  private int next, end, mark = UNMARKED, limit;
  private boolean skipNewline, markedSkip;

  public BufferedReader(Reader in) {
    this(in, 8192);
  }

  public BufferedReader(Reader in, int size) {
    super(in);
    if (size <= 0) throw new IllegalArgumentException("Buffer size <= 0");
    this.in = in;
    units = new char[size];
  }

  private void open() throws IOException {
    if (in == null) throw new IOException("Stream closed");
  }

  /** Reads more, and keeps what reset() can go back to. */
  private void fill() throws IOException {
    int start = 0;
    if (mark >= 0) {
      int kept = next - mark;
      if (kept >= limit) {
        mark = INVALID;
        limit = 0;
      } else {
        char[] target = units;
        if (limit > units.length) target = new char[Math.min(units.length * 2, limit)];
        System.arraycopy(units, mark, target, 0, kept);
        units = target;
        mark = 0;
        next = end = start = kept;
      }
    }
    int read;
    do {
      read = in.read(units, start, units.length - start);
    } while (read == 0);
    if (read > 0) {
      end = start + read;
      next = start;
    }
  }

  public int read() throws IOException {
    open();
    for (;;) {
      if (next >= end) {
        fill();
        if (next >= end) return -1;
      }
      if (skipNewline) {
        skipNewline = false;
        if (units[next] == '\n') {
          next++;
          continue;
        }
      }
      return units[next++];
    }
  }

  private int some(char[] target, int start, int count) throws IOException {
    if (next >= end) {
      if (count >= units.length && mark <= UNMARKED && !skipNewline) return in.read(target, start, count);
      fill();
    }
    if (next >= end) return -1;
    if (skipNewline) {
      skipNewline = false;
      if (units[next] == '\n') {
        next++;
        if (next >= end) fill();
        if (next >= end) return -1;
      }
    }
    int part = Math.min(count, end - next);
    System.arraycopy(units, next, target, start, part);
    next += part;
    return part;
  }

  public int read(char[] target, int start, int count) throws IOException {
    open();
    Ranges.check(start, count, target.length);
    if (count == 0) return 0;
    int done = some(target, start, count);
    if (done <= 0) return done;
    while (done < count && in.ready()) {
      int read = some(target, start + done, count - done);
      if (read <= 0) break;
      done += read;
    }
    return done;
  }

  /** A line, where SKIP leaves out a newline in front of it. ENDED tells of its end. */
  String line(boolean skip, boolean[] ended) throws IOException {
    StringBuilder text = null;
    open();
    boolean leave = skipNewline || skip;
    if (ended != null) ended[0] = false;
    for (;;) {
      if (next >= end) fill();
      if (next >= end) return text != null && text.length() > 0 ? text.toString() : null;
      if (leave && units[next] == '\n') next++;
      skipNewline = false;
      leave = false;
      int i = next;
      char c = 0;
      while (i < end && (c = units[i]) != '\n' && c != '\r') i++;
      boolean found = i < end;
      int start = next;
      next = i;
      if (found) {
        if (ended != null) ended[0] = true;
        next++;
        if (c == '\r') skipNewline = true;
        if (text == null) return new String(units, start, i - start);
        text.append(units, start, i - start);
        return text.toString();
      }
      if (text == null) text = new StringBuilder(80);
      text.append(units, start, i - start);
    }
  }

  public String readLine() throws IOException {
    return line(false, null);
  }

  public long skip(long count) throws IOException {
    if (count < 0) throw new IllegalArgumentException("skip value is negative");
    open();
    long left = count;
    while (left > 0) {
      if (next >= end) fill();
      if (next >= end) break;
      if (skipNewline) {
        skipNewline = false;
        if (units[next] == '\n') next++;
      }
      int ready = end - next;
      if (left <= ready) {
        next += (int) left;
        left = 0;
      } else {
        left -= ready;
        next = end;
      }
    }
    return count - left;
  }

  public boolean ready() throws IOException {
    open();
    if (skipNewline) {
      if (next >= end && in.ready()) fill();
      if (next < end) {
        if (units[next] == '\n') next++;
        skipNewline = false;
      }
    }
    return next < end || in.ready();
  }

  public boolean markSupported() {
    return true;
  }

  public void mark(int limit) throws IOException {
    if (limit < 0) throw new IllegalArgumentException("Read-ahead limit < 0");
    open();
    this.limit = limit;
    mark = next;
    markedSkip = skipNewline;
  }

  public void reset() throws IOException {
    open();
    if (mark < 0) throw new IOException(mark == INVALID ? "Mark invalid" : "Stream not marked");
    next = mark;
    skipNewline = markedSkip;
  }

  public void close() throws IOException {
    if (in == null) return;
    try {
      in.close();
    } finally {
      in = null;
      units = null;
    }
  }

  public Stream<String> lines() {
    ArrayList<String> none = new ArrayList<String>();
    return Stream.iterate(new LineCursor(this), c -> c.more(), c -> c).map(c -> c.take());
  }
}
