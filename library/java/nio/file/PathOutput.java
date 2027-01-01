package java.nio.file;

import java.io.IOException;
import java.io.OutputStream;
import java.io.SystemFiles;

/** What Files.newOutputStream gives. */
class PathOutput extends OutputStream {
  private final Path path;
  private final boolean append, removes;
  private int file;
  private double place;

  PathOutput(Path path, int file, boolean append, boolean removes) {
    this.path = path;
    this.file = file;
    this.append = append;
    this.removes = removes;
  }

  public void write(int value) throws IOException {
    write(new byte[] {(byte) value}, 0, 1);
  }

  public void write(byte[] data, int start, int count) throws IOException {
    if (start < 0 || count < 0 || count > data.length - start) throw new IndexOutOfBoundsException();
    if (file < 0) throw new java.nio.channels.ClosedChannelException();
    if (count > 0 && SystemFiles.fileWrite(file, data, start, count, -1) < 0)
      throw new IOException(SystemFiles.reason(SystemFiles.fileError()));
  }

  public void close() throws IOException {
    if (file < 0) return;
    SystemFiles.fileCall("close", file, 0);
    file = -1;
    if (removes) Files.deleteIfExists(path);
  }
}
