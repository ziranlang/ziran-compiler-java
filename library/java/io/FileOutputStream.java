package java.io;

public class FileOutputStream extends OutputStream {
  private final FileDescriptor file;

  public FileOutputStream(String path) throws FileNotFoundException {
    this(new File(path), false);
  }

  public FileOutputStream(String path, boolean append) throws FileNotFoundException {
    this(new File(path), append);
  }

  public FileOutputStream(File path) throws FileNotFoundException {
    this(path, false);
  }

  public FileOutputStream(File path, boolean append) throws FileNotFoundException {
    file = FileDescriptor.open(path.getPath(), append ? "a" : "w");
  }

  public FileOutputStream(FileDescriptor file) {
    if (file == null) throw new NullPointerException();
    this.file = file;
  }

  public void write(int value) throws IOException {
    file.write(new byte[] {(byte) value}, 0, 1);
  }

  public void write(byte[] data) throws IOException {
    file.write(data, 0, data.length);
  }

  public void write(byte[] data, int start, int count) throws IOException {
    file.write(data, start, count);
  }

  public final FileDescriptor getFD() {
    return file;
  }

  public void close() throws IOException {
    file.close();
  }
}
