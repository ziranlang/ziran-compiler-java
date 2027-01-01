package java.nio.file;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.util.Iterator;

public interface Path extends Comparable<Path>, Iterable<Path>, Watchable {
  static Path of(String first, String... more) {
    return FileSystems.getDefault().getPath(first, more);
  }

  static Path of(URI uri) {
    return new SystemPath(new File(uri).getPath());
  }

  FileSystem getFileSystem();

  boolean isAbsolute();

  Path getRoot();

  Path getFileName();

  Path getParent();

  int getNameCount();

  Path getName(int index);

  Path subpath(int start, int end);

  boolean startsWith(Path other);

  default boolean startsWith(String other) {
    return startsWith(getFileSystem().getPath(other));
  }

  boolean endsWith(Path other);

  default boolean endsWith(String other) {
    return endsWith(getFileSystem().getPath(other));
  }

  Path normalize();

  Path resolve(Path other);

  default Path resolve(String other) {
    return resolve(getFileSystem().getPath(other));
  }

  default Path resolveSibling(Path other) {
    if (other == null) throw new NullPointerException();
    Path parent = getParent();
    return parent == null ? other : parent.resolve(other);
  }

  default Path resolveSibling(String other) {
    return resolveSibling(getFileSystem().getPath(other));
  }

  Path relativize(Path other);

  URI toUri();

  Path toAbsolutePath();

  Path toRealPath(LinkOption... options) throws IOException;

  default File toFile() {
    return new File(toString());
  }

  Iterator<Path> iterator();

  int compareTo(Path other);

  boolean equals(Object other);

  int hashCode();

  String toString();
}
