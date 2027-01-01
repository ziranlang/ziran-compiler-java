package java.util.zip;

import java.io.IOException;
import java.io.InputStream;

/** The bytes of one entry as they stand in the file. */
class ZipPart extends InputStream {
  private final ZipFile file;
  private long place, left;

  ZipPart(ZipFile file, long place, long size) {
    this.file = file;
    this.place = place;
    left = size;
  }

  public int read() throws IOException {
    byte[] one = new byte[1];
    return read(one, 0, 1) == 1 ? one[0] & 255 : -1;
  }

  public int read(byte[] target, int start, int count) throws IOException {
    if (left <= 0) return -1;
    if (count <= 0) return 0;
    int size = file.readAt(place, target, start, (int) Math.min(count, left));
    if (size > 0) {
      place += size;
      left -= size;
    }
    return size;
  }

  public long skip(long count) throws IOException {
    long done = count <= 0 ? 0 : Math.min(count, left);
    place += done;
    left -= done;
    return done;
  }

  public int available() {
    return (int) Math.min(left, Integer.MAX_VALUE);
  }

  public void close() {
    left = 0;
  }
}
