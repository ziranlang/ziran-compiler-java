package java.io;

import java.nio.charset.Charset;

public class FileReader extends InputStreamReader {
  public FileReader(String path) throws FileNotFoundException {
    super(new FileInputStream(path));
  }

  public FileReader(File path) throws FileNotFoundException {
    super(new FileInputStream(path));
  }

  public FileReader(FileDescriptor file) {
    super(new FileInputStream(file));
  }

  public FileReader(String path, Charset charset) throws IOException {
    super(new FileInputStream(path), charset);
  }

  public FileReader(File path, Charset charset) throws IOException {
    super(new FileInputStream(path), charset);
  }
}
