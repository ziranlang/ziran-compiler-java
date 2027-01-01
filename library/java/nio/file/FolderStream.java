package java.nio.file;

import java.io.IOException;
import java.util.Iterator;
import java.util.NoSuchElementException;

/** The entries of a folder, in the order of the system. */
class FolderStream implements DirectoryStream<Path>, Iterator<Path> {
  private final Path folder;
  private final String[] names;
  private final DirectoryStream.Filter<? super Path> filter;
  private boolean closed, taken;
  private int at;
  private Path next;

  FolderStream(Path folder, String[] names, DirectoryStream.Filter<? super Path> filter) {
    this.folder = folder;
    this.names = names;
    this.filter = filter;
  }

  public Iterator<Path> iterator() {
    if (closed) throw new IllegalStateException("Directory stream is closed");
    if (taken) throw new IllegalStateException("Iterator already obtained");
    taken = true;
    return this;
  }

  public boolean hasNext() {
    while (next == null && !closed && at < names.length) {
      Path path = folder.resolve(names[at++]);
      try {
        if (filter == null || filter.accept(path)) next = path;
      } catch (IOException error) {
        throw new DirectoryIteratorException(error);
      }
    }
    return next != null;
  }

  public Path next() {
    if (!hasNext()) throw new NoSuchElementException();
    Path path = next;
    next = null;
    return path;
  }

  public void remove() {
    throw new UnsupportedOperationException("remove");
  }

  public void close() {
    closed = true;
  }
}
