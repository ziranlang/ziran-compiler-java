package java.nio.file;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

class SystemFileSystem extends FileSystem {
  public void close() throws IOException {
    throw new UnsupportedOperationException();
  }

  public boolean isOpen() {
    return true;
  }

  public boolean isReadOnly() {
    return false;
  }

  public String getSeparator() {
    return "/";
  }

  public Iterable<Path> getRootDirectories() {
    ArrayList<Path> roots = new ArrayList<Path>();
    roots.add(new SystemPath("/"));
    return roots;
  }

  public Iterable<FileStore> getFileStores() {
    ArrayList<FileStore> stores = new ArrayList<FileStore>();
    stores.add(new SystemStore(new SystemPath("/")));
    return stores;
  }

  public Set<String> supportedFileAttributeViews() {
    HashSet<String> names = new HashSet<String>();
    for (String name : new String[] {"basic", "posix", "unix", "owner"}) names.add(name);
    return names;
  }

  public Path getPath(String first, String... more) {
    if (more.length == 0) return new SystemPath(first);
    StringBuilder text = new StringBuilder(first);
    for (String part : more) {
      if (part.isEmpty()) continue;
      if (text.length() > 0) text.append('/');
      text.append(part);
    }
    return new SystemPath(text.toString());
  }

  public PathMatcher getPathMatcher(String pattern) {
    int colon = pattern.indexOf(':');
    if (colon <= 0) throw new IllegalArgumentException();
    String kind = pattern.substring(0, colon), text = pattern.substring(colon + 1);
    if (!kind.equalsIgnoreCase("glob") && !kind.equalsIgnoreCase("regex"))
      throw new UnsupportedOperationException("Syntax '" + kind + "' not recognized");
    Pattern wanted = Pattern.compile(kind.equalsIgnoreCase("glob") ? Glob.regex(text) : text);
    return path -> wanted.matcher(path.toString()).matches();
  }

  public WatchService newWatchService() {
    return new SystemWatcher();
  }
}
