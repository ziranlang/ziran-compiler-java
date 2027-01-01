package java.nio.file;

public final class FileSystems {
  private static final FileSystem only = new SystemFileSystem();

  private FileSystems() {}

  public static FileSystem getDefault() {
    return only;
  }
}
