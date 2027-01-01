package java.io;

public final class FileDescriptor {
  public static final FileDescriptor in = new FileDescriptor(0), out = new FileDescriptor(1), err = new FileDescriptor(2);

  /** The number of the open file, or -1. */
  int number;
  /** The next place to read or write, or -1 if the system keeps it, as for a pipe. */
  double position = -1;

  public FileDescriptor() {
    this(-1);
  }

  private FileDescriptor(int number) {
    this.number = number;
  }

  /** Opens a file with the flags of fopen, or "c" to read, write and create. */
  static FileDescriptor open(String path, String flags) throws FileNotFoundException {
    if (path.indexOf(0) >= 0) throw new FileNotFoundException("Invalid file path");
    FileDescriptor file = new FileDescriptor(SystemFiles.fileOpen(path, flags));
    String error = SystemFiles.fileError();
    if (file.number >= 0) {
      double[] status = SystemFiles.fileOpenStatus(file.number);
      if (SystemFiles.isFolder(status)) {
        file.close();
        error = "EISDIR";
      } else if (SystemFiles.isFile(status) && !flags.equals("a")) file.position = 0;
    }
    if (file.number < 0) throw new FileNotFoundException(path + " (" + SystemFiles.reason(error) + ")");
    return file;
  }

  public boolean valid() {
    return number >= 0;
  }

  public void sync() throws SyncFailedException {
    if (number < 0 || SystemFiles.fileCall("fsync", number, 0) < 0) throw new SyncFailedException("sync failed");
  }

  void close() {
    int file = number;
    number = -1;
    if (file > 2) SystemFiles.fileCall("close", file, 0);
  }

  private int opened() throws IOException {
    if (number < 0) throw new IOException("Stream Closed");
    return number;
  }

  private static double checked(double result) throws IOException {
    if (result < 0) throw new IOException(SystemFiles.reason(SystemFiles.fileError()));
    return result;
  }

  int read(byte[] target, int start, int count) throws IOException {
    Ranges.check(start, count, target.length);
    if (count == 0) return 0;
    int size = (int) checked(SystemFiles.fileRead(opened(), target, start, Math.min(count, 1 << 20), position));
    if (position >= 0) position += size;
    return size == 0 ? -1 : size;
  }

  void write(byte[] data, int start, int count) throws IOException {
    Ranges.check(start, count, data.length);
    if (count == 0) return;
    checked(SystemFiles.fileWrite(opened(), data, start, count, position));
    if (position >= 0) position += count;
  }

  double length() throws IOException {
    double[] status = SystemFiles.fileOpenStatus(opened());
    return status == null ? checked(-1) : status[SystemFiles.SIZE];
  }

  void setLength(double length) throws IOException {
    checked(SystemFiles.fileCall("ftruncate", opened(), length));
    if (position > length) position = length;
  }

  double tell() throws IOException {
    return position >= 0 ? position : checked(SystemFiles.fileCall("tell", opened(), 0));
  }
}
