package java.io;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Path;
import java.util.Arrays;

public class File implements Comparable<File>, Serializable {
  public static final char separatorChar = '/', pathSeparatorChar = ':';
  public static final String separator = "/", pathSeparator = ":";
  private final String path;

  public File(String path) {
    this.path = normal(path);
  }

  public File(String parent, String child) {
    String name = normal(child);
    path = parent == null ? name : joined(parent.isEmpty() ? "/" : normal(parent), name);
  }

  public File(File parent, String child) {
    String name = normal(child);
    path = parent == null ? name : joined(parent.path.isEmpty() ? "/" : parent.path, name);
  }

  public File(URI uri) {
    this(place(uri));
  }

  private static String place(URI uri) {
    if (!uri.isAbsolute()) throw new IllegalArgumentException("URI is not absolute");
    if (uri.isOpaque()) throw new IllegalArgumentException("URI is not hierarchical");
    if (!"file".equalsIgnoreCase(uri.getScheme())) throw new IllegalArgumentException("URI scheme is not \"file\"");
    if (uri.getRawAuthority() != null) throw new IllegalArgumentException("URI has an authority component");
    if (uri.getRawFragment() != null) throw new IllegalArgumentException("URI has a fragment component");
    if (uri.getRawQuery() != null) throw new IllegalArgumentException("URI has a query component");
    if (uri.getPath().isEmpty()) throw new IllegalArgumentException("URI path component is empty");
    return uri.getPath();
  }

  /** A path without repeated slashes, and without one at its end. */
  private static String normal(String path) {
    int size = path.length();
    if (!path.contains("//") && (size < 2 || path.charAt(size - 1) != '/')) return path;
    StringBuilder text = new StringBuilder();
    for (int i = 0; i < size; i++) {
      char c = path.charAt(i);
      if (c != '/' || text.length() == 0 || text.charAt(text.length() - 1) != '/') text.append(c);
    }
    if (text.length() > 1 && text.charAt(text.length() - 1) == '/') text.setLength(text.length() - 1);
    return text.toString();
  }

  private static String joined(String parent, String child) {
    if (child.isEmpty()) return parent;
    if (child.charAt(0) == '/') return parent.equals("/") ? child : parent + child;
    return parent.equals("/") ? "/" + child : parent + "/" + child;
  }

  public static File[] listRoots() {
    return new File[] {new File("/")};
  }

  public static File createTempFile(String prefix, String suffix) throws IOException {
    return createTempFile(prefix, suffix, null);
  }

  public static File createTempFile(String prefix, String suffix, File folder) throws IOException {
    if (prefix.length() < 3)
      throw new IllegalArgumentException("Prefix string \"" + prefix + "\" too short: length must be at least 3");
    File parent = folder == null ? new File(System.getProperty("java.io.tmpdir")) : folder;
    String start = new File(prefix).getName(), end = suffix == null ? ".tmp" : suffix;
    for (;;) {
      String number = "" + (1 + (int) (Math.random() * 999999999)) + (1000000000 + (int) (Math.random() * 999999999));
      File file = new File(parent, start + number + end);
      if (!file.getName().equals(start + number + end)) throw new IOException("Unable to create temporary file, " + file);
      if (file.createNewFile()) return file;
    }
  }

  public String getName() {
    return path.substring(path.lastIndexOf('/') + 1);
  }

  public String getParent() {
    int slash = path.lastIndexOf('/');
    if (slash > 0) return path.substring(0, slash);
    return slash == 0 && path.length() > 1 ? "/" : null;
  }

  public File getParentFile() {
    String parent = getParent();
    return parent == null ? null : new File(parent);
  }

  public String getPath() {
    return path;
  }

  public boolean isAbsolute() {
    return path.startsWith("/");
  }

  public String getAbsolutePath() {
    return isAbsolute() ? path : joined(normal(System.getProperty("user.dir")), path);
  }

  public File getAbsoluteFile() {
    return new File(getAbsolutePath());
  }

  public String getCanonicalPath() throws IOException {
    if (path.indexOf(0) >= 0) throw new IOException("Invalid file path");
    /* Resolve "." and "..", where a folder that exists may be a link. */
    String done = "/";
    for (String part : getAbsolutePath().split("/")) {
      if (part.isEmpty() || part.equals(".")) continue;
      if (part.equals("..")) done = done.lastIndexOf('/') > 0 ? done.substring(0, done.lastIndexOf('/')) : "/";
      else {
        String next = joined(done, part), real = SystemFiles.fileResolve("realpath", next);
        done = real == null ? next : real;
      }
    }
    return done;
  }

  public File getCanonicalFile() throws IOException {
    return new File(getCanonicalPath());
  }

  public URI toURI() {
    try {
      String place = getAbsolutePath();
      if (!place.endsWith("/") && isDirectory()) place += "/";
      if (place.startsWith("//")) place = "//" + place;
      return new URI("file", null, place, null);
    } catch (URISyntaxException never) {
      throw new Error(never);
    }
  }

  @Deprecated
  public URL toURL() throws MalformedURLException {
    String place = getAbsolutePath();
    return new URL("file", "", !place.endsWith("/") && isDirectory() ? place + "/" : place);
  }

  public Path toPath() {
    return Path.of(path);
  }

  private double[] status() {
    return path.isEmpty() || path.indexOf(0) >= 0 ? null : SystemFiles.fileStatus(path, true);
  }

  private boolean access(int kind) {
    return !path.isEmpty() && SystemFiles.fileChange("access", path, kind) >= 0;
  }

  public boolean canRead() {
    return access(4);
  }

  public boolean canWrite() {
    return access(2);
  }

  public boolean canExecute() {
    return access(1);
  }

  public boolean exists() {
    return status() != null;
  }

  public boolean isDirectory() {
    return SystemFiles.isFolder(status());
  }

  public boolean isFile() {
    return SystemFiles.isFile(status());
  }

  public boolean isHidden() {
    return getName().startsWith(".");
  }

  public long lastModified() {
    double[] status = status();
    return status == null ? 0 : (long) (status[SystemFiles.CHANGED] * 1000 + Math.floor(status[SystemFiles.CHANGED + 1] / 1000000));
  }

  public long length() {
    double[] status = status();
    return status == null ? 0 : (long) status[SystemFiles.SIZE];
  }

  public boolean createNewFile() throws IOException {
    if (path.indexOf(0) >= 0) throw new IOException("Invalid file path");
    int file = SystemFiles.fileOpen(path, "wx");
    if (file >= 0) {
      SystemFiles.fileCall("close", file, 0);
      return true;
    }
    String error = SystemFiles.fileError();
    if (error.equals("EEXIST")) return false;
    throw new IOException(SystemFiles.reason(error));
  }

  public boolean delete() {
    return !path.isEmpty() && SystemFiles.fileChange("remove", path, 0) >= 0;
  }

  public void deleteOnExit() {
    DeleteOnExit.add(path);
  }

  public String[] list() {
    return path.isEmpty() ? null : SystemFiles.fileNames(path);
  }

  public String[] list(FilenameFilter filter) {
    String[] names = list();
    if (names == null || filter == null) return names;
    String[] taken = new String[names.length];
    int count = 0;
    for (String name : names) if (filter.accept(this, name)) taken[count++] = name;
    return Arrays.copyOf(taken, count);
  }

  private File[] files(String[] names) {
    if (names == null) return null;
    File[] files = new File[names.length];
    for (int i = 0; i < names.length; i++) files[i] = new File(this, names[i]);
    return files;
  }

  public File[] listFiles() {
    return files(list());
  }

  public File[] listFiles(FilenameFilter filter) {
    return files(list(filter));
  }

  public File[] listFiles(FileFilter filter) {
    File[] files = files(list());
    if (files == null || filter == null) return files;
    File[] taken = new File[files.length];
    int count = 0;
    for (File file : files) if (filter.accept(file)) taken[count++] = file;
    return Arrays.copyOf(taken, count);
  }

  public boolean mkdir() {
    return !path.isEmpty() && SystemFiles.fileChange("mkdir", path, 0777) >= 0;
  }

  public boolean mkdirs() {
    if (exists()) return false;
    if (mkdir()) return true;
    File place;
    try {
      place = getCanonicalFile();
    } catch (IOException wrong) {
      return false;
    }
    File parent = place.getParentFile();
    return parent != null && (parent.mkdirs() || parent.exists()) && place.mkdir();
  }

  public boolean renameTo(File target) {
    if (target == null) throw new NullPointerException();
    return !path.isEmpty() && !target.path.isEmpty() && SystemFiles.filePair("rename", path, target.path) >= 0;
  }

  public boolean setLastModified(long time) {
    if (time < 0) throw new IllegalArgumentException("Negative time");
    double seconds = Math.floor((double) time / 1000);
    return !path.isEmpty() && SystemFiles.fileTimes(path, seconds, ((double) time - seconds * 1000) * 1000000, 0, -1) >= 0;
  }

  private boolean allow(int kind, boolean on, boolean ownerOnly) {
    double[] status = status();
    if (status == null) return false;
    int bits = ownerOnly ? kind << 6 : kind << 6 | kind << 3 | kind, mode = (int) status[SystemFiles.MODE] & 07777;
    return SystemFiles.fileChange("chmod", path, on ? mode | bits : mode & ~bits) >= 0;
  }

  public boolean setReadOnly() {
    return allow(2, false, false);
  }

  public boolean setWritable(boolean on, boolean ownerOnly) {
    return allow(2, on, ownerOnly);
  }

  public boolean setWritable(boolean on) {
    return allow(2, on, true);
  }

  public boolean setReadable(boolean on, boolean ownerOnly) {
    return allow(4, on, ownerOnly);
  }

  public boolean setReadable(boolean on) {
    return allow(4, on, true);
  }

  public boolean setExecutable(boolean on, boolean ownerOnly) {
    return allow(1, on, ownerOnly);
  }

  public boolean setExecutable(boolean on) {
    return allow(1, on, true);
  }

  private long space(int kind) {
    double[] space = path.isEmpty() ? null : SystemFiles.fileSpace(path);
    return space == null ? 0 : (long) space[kind];
  }

  public long getTotalSpace() {
    return space(0);
  }

  public long getFreeSpace() {
    return space(1);
  }

  public long getUsableSpace() {
    return space(2);
  }

  public int compareTo(File other) {
    return path.compareTo(other.path);
  }

  public boolean equals(Object other) {
    return other instanceof File && ((File) other).path.equals(path);
  }

  public int hashCode() {
    return path.hashCode() ^ 1234321;
  }

  public String toString() {
    return path;
  }
}
