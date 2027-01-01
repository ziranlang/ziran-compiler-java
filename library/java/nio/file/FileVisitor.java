package java.nio.file;

import java.io.IOException;
import java.nio.file.attribute.BasicFileAttributes;

public interface FileVisitor<T> {
  FileVisitResult preVisitDirectory(T folder, BasicFileAttributes attributes) throws IOException;

  FileVisitResult visitFile(T file, BasicFileAttributes attributes) throws IOException;

  FileVisitResult visitFileFailed(T file, IOException error) throws IOException;

  FileVisitResult postVisitDirectory(T folder, IOException error) throws IOException;
}
