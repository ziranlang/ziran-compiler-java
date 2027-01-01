package java.io;

import java.util.Enumeration;
import java.util.Vector;

public class SequenceInputStream extends InputStream {
  private final Enumeration<? extends InputStream> rest;
  private InputStream in;

  public SequenceInputStream(Enumeration<? extends InputStream> all) {
    rest = all;
    next();
  }

  public SequenceInputStream(InputStream first, InputStream second) {
    Vector<InputStream> all = new Vector<InputStream>(2);
    all.addElement(first);
    all.addElement(second);
    rest = all.elements();
    next();
  }

  private void next() {
    if (rest.hasMoreElements()) {
      in = (InputStream) rest.nextElement();
      if (in == null) throw new NullPointerException();
    } else in = null;
  }

  public int available() throws IOException {
    return in == null ? 0 : in.available();
  }

  public int read() throws IOException {
    while (in != null) {
      int value = in.read();
      if (value != -1) return value;
      in.close();
      next();
    }
    return -1;
  }

  public int read(byte[] target, int start, int count) throws IOException {
    if (in == null) return -1;
    if (target == null) throw new NullPointerException();
    Ranges.check(start, count, target.length);
    if (count == 0) return 0;
    do {
      int read = in.read(target, start, count);
      if (read > 0) return read;
      in.close();
      next();
    } while (in != null);
    return -1;
  }

  public void close() throws IOException {
    IOException failure = null;
    while (in != null) {
      try {
        in.close();
      } catch (IOException error) {
        if (failure == null) failure = error;
        else failure.addSuppressed(error);
      }
      next();
    }
    if (failure != null) throw failure;
  }
}
