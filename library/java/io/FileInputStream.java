package java.io;

public class FileInputStream extends InputStream {
  private final FileDescriptor file;

  public FileInputStream(String path) throws FileNotFoundException {
    file = FileDescriptor.open(new File(path).getPath(), "r");
  }

  public FileInputStream(File path) throws FileNotFoundException {
    file = FileDescriptor.open(path.getPath(), "r");
  }

  public FileInputStream(FileDescriptor file) {
    if (file == null) throw new NullPointerException();
    this.file = file;
  }

  public int read() throws IOException {
    byte[] one = new byte[1];
    return file.read(one, 0, 1) < 0 ? -1 : one[0] & 255;
  }

  public int read(byte[] target) throws IOException {
    return file.read(target, 0, target.length);
  }

  public int read(byte[] target, int start, int count) throws IOException {
    return file.read(target, start, count);
  }

  public long skip(long count) throws IOException {
    if (file.position < 0) return super.skip(count);
    file.length();
    if (file.position + count < 0) throw new IOException("Invalid argument");
    file.position += count;
    return count;
  }

  public int available() throws IOException {
    double left = file.length() - file.position;
    return file.position < 0 || left < 0 ? 0 : (int) Math.min(left, Integer.MAX_VALUE);
  }

  public final FileDescriptor getFD() {
    return file;
  }

  public void close() throws IOException {
    file.close();
  }
}
