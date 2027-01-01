package java.nio.file;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;

/** Goes through a tree of files, each folder before what it holds. */
class TreeCursor {
  private static class Level {
    final Path folder;
    final String[] names;
    final Object key;
    int next;

    Level(Path folder, String[] names, Object key) {
      this.folder = folder;
      this.names = names;
      this.key = key;
    }
  }

  private final ArrayList<Level> levels = new ArrayList<Level>();
  private final int depth;
  private final boolean follows;
  private Path next;
  private BasicFileAttributes attributes;
  private boolean closed;

  TreeCursor(Path start, int depth, FileVisitOption[] options) throws IOException {
    if (depth < 0) throw new IllegalArgumentException("'maxDepth' is negative");
    this.depth = depth;
    follows = options.length > 0;
    look(start);
  }

  static BasicFileAttributes look(Path path, boolean follows) throws IOException {
    if (follows) {
      try {
        return Files.attributes(path);
      } catch (IOException broken) {
        // A link that leads nowhere is a file itself.
      }
    }
    return Files.attributes(path, LinkOption.NOFOLLOW_LINKS);
  }

  private void look(Path path) throws IOException {
    attributes = look(path, follows);
    next = path;
  }

  boolean more() {
    if (closed) throw new IllegalStateException();
    return next != null;
  }

  BasicFileAttributes attributes() {
    return attributes;
  }

  Path path() {
    return next;
  }

  /** Answers the path here and goes to the next one. */
  Path take() {
    Path path = next;
    try {
      if (attributes.isDirectory() && levels.size() < depth) {
        for (Level above : levels)
          if (follows && above.key.equals(attributes.fileKey())) throw new FileSystemLoopException(path.toString());
        levels.add(new Level(path, Files.names(path), attributes.fileKey()));
      }
      next = null;
      while (next == null && !levels.isEmpty()) {
        Level level = levels.get(levels.size() - 1);
        if (level.next == level.names.length) levels.remove(levels.size() - 1);
        else look(level.folder.resolve(level.names[level.next++]));
      }
    } catch (IOException error) {
      throw new UncheckedIOException(error);
    }
    return path;
  }

  void close() {
    closed = true;
  }
}
