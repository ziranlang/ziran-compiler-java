package java.io;

import java.nio.charset.Charset;

public class FileWriter extends OutputStreamWriter {
  public FileWriter(String path) throws IOException {
    super(new FileOutputStream(path));
  }

  public FileWriter(String path, boolean append) throws IOException {
    super(new FileOutputStream(path, append));
  }

  public FileWriter(File path) throws IOException {
    super(new FileOutputStream(path));
  }

  public FileWriter(File path, boolean append) throws IOException {
    super(new FileOutputStream(path, append));
  }

  public FileWriter(FileDescriptor file) {
    super(new FileOutputStream(file));
  }

  public FileWriter(String path, Charset charset) throws IOException {
    super(new FileOutputStream(path), charset);
  }

  public FileWriter(String path, Charset charset, boolean append) throws IOException {
    super(new FileOutputStream(path, append), charset);
  }

  public FileWriter(File path, Charset charset) throws IOException {
    super(new FileOutputStream(path), charset);
  }

  public FileWriter(File path, Charset charset, boolean append) throws IOException {
    super(new FileOutputStream(path, append), charset);
  }
}
