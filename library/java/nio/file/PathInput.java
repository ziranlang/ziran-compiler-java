package java.nio.file;

import java.io.IOException;
import java.io.InputStream;
import java.io.SystemFiles;

/** What Files.newInputStream gives. */
class PathInput extends InputStream {
  private final Path path;
  private int file;

  PathInput(Path path, int file) {
    this.path = path;
    this.file = file;
  }

  public int read() throws IOException {
    byte[] one = new byte[1];
    return read(one, 0, 1) < 0 ? -1 : one[0] & 255;
  }

  public int read(byte[] target, int start, int count) throws IOException {
    if (start < 0 || count < 0 || count > target.length - start) throw new IndexOutOfBoundsException();
    if (file < 0) throw new java.nio.channels.ClosedChannelException();
    if (count == 0) return 0;
    int size = SystemFiles.fileRead(file, target, start, Math.min(count, 1 << 20), -1);
    if (size < 0) throw new IOException(SystemFiles.reason(SystemFiles.fileError()));
    return size == 0 ? -1 : size;
  }

  public int available() throws IOException {
    if (file < 0) throw new java.nio.channels.ClosedChannelException();
    double[] status = SystemFiles.fileOpenStatus(file);
    double left = status[SystemFiles.SIZE] - SystemFiles.fileCall("tell", file, 0);
    return left <= 0 || !SystemFiles.isFile(status) ? 0 : (int) Math.min(left, Integer.MAX_VALUE);
  }

  public void close() {
    if (file >= 0) SystemFiles.fileCall("close", file, 0);
    file = -1;
  }
}
