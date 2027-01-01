package java.nio.file;

import java.io.File;
import java.io.IOException;
import java.io.SystemFiles;
import java.net.URI;
import java.util.ArrayList;
import java.util.Iterator;

/** A path of the system: names with a slash between them, and one before them if it is absolute. */
class SystemPath implements Path {
  private final String path;
  private String[] names;

  SystemPath(String path) {
    if (path.indexOf(0) >= 0) throw new InvalidPathException(path, "Nul character not allowed");
    this.path = path.contains("//") || path.length() > 1 && path.endsWith("/") ? new File(path).getPath() : path;
  }

  private static SystemPath joined(boolean absolute, String[] names, int start, int end) {
    StringBuilder text = new StringBuilder();
    for (int i = start; i < end; i++) {
      if (i > start || absolute) text.append('/');
      text.append(names[i]);
    }
    return new SystemPath(text.length() == 0 && absolute ? "/" : text.toString());
  }

  private String[] names() {
    if (names == null) {
      if (path.equals("/")) names = new String[0];
      else names = (isAbsolute() ? path.substring(1) : path).split("/", -1);
    }
    return names;
  }

  private static SystemPath of(Path path) {
    if (path == null) throw new NullPointerException();
    if (!(path instanceof SystemPath)) throw new ProviderMismatchException();
    return (SystemPath) path;
  }

  public FileSystem getFileSystem() {
    return FileSystems.getDefault();
  }

  public boolean isAbsolute() {
    return path.startsWith("/");
  }

  public Path getRoot() {
    return isAbsolute() ? new SystemPath("/") : null;
  }

  public Path getFileName() {
    if (path.equals("/")) return null;
    int slash = path.lastIndexOf('/');
    return slash < 0 ? this : new SystemPath(path.substring(slash + 1));
  }

  public Path getParent() {
    int slash = path.lastIndexOf('/');
    if (slash > 0) return new SystemPath(path.substring(0, slash));
    return slash == 0 && path.length() > 1 ? new SystemPath("/") : null;
  }

  public int getNameCount() {
    return names().length;
  }

  public Path getName(int index) {
    if (index < 0 || index >= names().length) throw new IllegalArgumentException();
    return new SystemPath(names()[index]);
  }

  public Path subpath(int start, int end) {
    if (start < 0 || start >= names().length || end > names().length || start >= end) throw new IllegalArgumentException();
    return joined(false, names(), start, end);
  }

  public boolean startsWith(Path other) {
    if (!(other instanceof SystemPath)) {
      if (other == null) throw new NullPointerException();
      return false;
    }
    SystemPath start = (SystemPath) other;
    String[] all = names(), first = start.names();
    if (start.isAbsolute() != isAbsolute() || first.length > all.length) return false;
    for (int i = 0; i < first.length; i++) if (!first[i].equals(all[i])) return false;
    return true;
  }

  public boolean endsWith(Path other) {
    if (!(other instanceof SystemPath)) {
      if (other == null) throw new NullPointerException();
      return false;
    }
    SystemPath end = (SystemPath) other;
    String[] all = names(), last = end.names();
    int before = all.length - last.length;
    if (before < 0 || end.isAbsolute() && (before > 0 || !isAbsolute())) return false;
    for (int i = 0; i < last.length; i++) if (!last[i].equals(all[before + i])) return false;
    return true;
  }

  public Path normalize() {
    String[] kept = new String[names().length];
    int count = 0;
    for (String name : names()) {
      if (name.equals(".")) continue;
      if (!name.equals("..")) kept[count++] = name;
      else if (count > 0 && !kept[count - 1].equals("..")) count--;
      else if (!isAbsolute()) kept[count++] = name;
    }
    return joined(isAbsolute(), kept, 0, count);
  }

  public Path resolve(Path other) {
    SystemPath next = of(other);
    if (next.isAbsolute() || path.isEmpty()) return next;
    if (next.path.isEmpty()) return this;
    return new SystemPath(path.equals("/") ? "/" + next.path : path + "/" + next.path);
  }

  public Path relativize(Path other) {
    SystemPath child = of(other);
    if (child.equals(this)) return new SystemPath("");
    if (isAbsolute() != child.isAbsolute()) throw new IllegalArgumentException("'other' is different type of Path");
    if (path.isEmpty()) return child;
    SystemPath base = (SystemPath) normalize(), goal = (SystemPath) child.normalize();
    String[] from = base.path.isEmpty() ? new String[0] : base.names(), to = goal.path.isEmpty() ? new String[0] : goal.names();
    int same = 0;
    while (same < from.length && same < to.length && from[same].equals(to[same])) same++;
    for (int i = same; i < from.length; i++)
      if (from[i].equals("..")) throw new IllegalArgumentException("Unable to compute relative  path from " + this + " to " + other);
    String[] steps = new String[from.length - same + to.length - same];
    int count = 0;
    for (int i = same; i < from.length; i++) steps[count++] = "..";
    for (int i = same; i < to.length; i++) steps[count++] = to[i];
    return joined(false, steps, 0, count);
  }

  public URI toUri() {
    return new File(path).toURI();
  }

  public Path toAbsolutePath() {
    return isAbsolute() ? this : new SystemPath(new File(path).getAbsolutePath());
  }

  public Path toRealPath(LinkOption... options) throws IOException {
    if (options.length == 0) {
      String real = SystemFiles.fileResolve("realpath", toAbsolutePath().toString());
      if (real == null) throw Problem.of(SystemFiles.fileError(), this);
      return new SystemPath(real);
    }
    if (SystemFiles.fileStatus(toAbsolutePath().toString(), false) == null) throw Problem.of(SystemFiles.fileError(), this);
    return toAbsolutePath().normalize();
  }

  public WatchKey register(WatchService watcher, WatchEvent.Kind<?>... events) throws IOException {
    return register(watcher, events, new WatchEvent.Modifier[0]);
  }

  public WatchKey register(WatchService watcher, WatchEvent.Kind<?>[] events, WatchEvent.Modifier... modifiers) throws IOException {
    if (watcher == null) throw new NullPointerException();
    if (!(watcher instanceof SystemWatcher)) throw new ProviderMismatchException();
    return ((SystemWatcher) watcher).watch(this, events);
  }

  public Iterator<Path> iterator() {
    ArrayList<Path> parts = new ArrayList<Path>();
    for (String name : names()) parts.add(new SystemPath(name));
    return parts.iterator();
  }

  public int compareTo(Path other) {
    return path.compareTo(of(other).path);
  }

  public boolean equals(Object other) {
    return other instanceof SystemPath && ((SystemPath) other).path.equals(path);
  }

  public int hashCode() {
    return path.hashCode();
  }

  public String toString() {
    return path;
  }
}
