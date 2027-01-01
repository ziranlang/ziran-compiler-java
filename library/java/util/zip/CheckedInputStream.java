package java.util.zip;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

public class CheckedInputStream extends FilterInputStream {
  private final Checksum sum;

  public CheckedInputStream(InputStream in, Checksum sum) {
    super(in);
    this.sum = sum;
  }

  public int read() throws IOException {
    int value = in.read();
    if (value != -1) sum.update(value);
    return value;
  }

  public int read(byte[] target, int start, int count) throws IOException {
    int size = in.read(target, start, count);
    if (size != -1) sum.update(target, start, size);
    return size;
  }

  public long skip(long count) throws IOException {
    byte[] room = new byte[512];
    long done = 0;
    while (done < count) {
      int size = read(room, 0, (int) Math.min(count - done, room.length));
      if (size == -1) break;
      done += size;
    }
    return done;
  }

  public Checksum getChecksum() {
    return sum;
  }
}
