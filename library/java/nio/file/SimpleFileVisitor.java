package java.nio.file;

import java.io.IOException;
import java.nio.file.attribute.BasicFileAttributes;

public class SimpleFileVisitor<T> implements FileVisitor<T> {
  protected SimpleFileVisitor() {}

  private static void given(Object value) {
    if (value == null) throw new NullPointerException();
  }

  public FileVisitResult preVisitDirectory(T folder, BasicFileAttributes attributes) throws IOException {
    given(folder);
    given(attributes);
    return FileVisitResult.CONTINUE;
  }

  public FileVisitResult visitFile(T file, BasicFileAttributes attributes) throws IOException {
    given(file);
    given(attributes);
    return FileVisitResult.CONTINUE;
  }

  public FileVisitResult visitFileFailed(T file, IOException error) throws IOException {
    given(file);
    throw error;
  }

  public FileVisitResult postVisitDirectory(T folder, IOException error) throws IOException {
    given(folder);
    if (error != null) throw error;
    return FileVisitResult.CONTINUE;
  }
}
