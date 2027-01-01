package java.nio.file;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.Encoding;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.SystemFiles;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.attribute.Account;
import java.nio.file.attribute.BasicFileAttributeView;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.FileAttributeView;
import java.nio.file.attribute.FileOwnerAttributeView;
import java.nio.file.attribute.FileTime;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.nio.file.attribute.SystemAttributes;
import java.nio.file.attribute.SystemView;
import java.nio.file.attribute.UserPrincipal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.stream.Stream;

public final class Files {
  private Files() {}

  // ---- What the system says ----

  private static boolean follows(LinkOption[] options) {
    for (LinkOption option : options) {
      if (option == null) throw new NullPointerException();
      return false;
    }
    return true;
  }

  private static double[] status(Path path, LinkOption[] options) {
    return SystemFiles.fileStatus(path.toString().isEmpty() ? "." : path.toString(), follows(options));
  }

  /** For the classes beside this one. */
  public static SystemAttributes attributes(Path path, LinkOption... options) throws IOException {
    double[] status = status(path, options);
    if (status == null) throw Problem.of(SystemFiles.fileError(), path);
    return new SystemAttributes(status);
  }

  static String[] names(Path folder) throws IOException {
    String[] names = SystemFiles.fileNames(folder.toString().isEmpty() ? "." : folder.toString());
    if (names != null) return names;
    String error = SystemFiles.fileError();
    if (error.equals("ENOTDIR")) throw new NotDirectoryException(folder.toString());
    throw Problem.of(error, folder);
  }

  public static boolean exists(Path path, LinkOption... options) {
    return status(path, options) != null;
  }

  public static boolean notExists(Path path, LinkOption... options) {
    return status(path, options) == null && SystemFiles.fileError().equals("ENOENT");
  }

  public static boolean isDirectory(Path path, LinkOption... options) {
    return SystemFiles.isFolder(status(path, options));
  }

  public static boolean isRegularFile(Path path, LinkOption... options) {
    return SystemFiles.isFile(status(path, options));
  }

  public static boolean isSymbolicLink(Path path) {
    return SystemFiles.isLink(status(path, new LinkOption[] {LinkOption.NOFOLLOW_LINKS}));
  }

  public static boolean isHidden(Path path) throws IOException {
    Path name = path.getFileName();
    return name != null && name.toString().startsWith(".");
  }

  private static boolean access(Path path, int kind) {
    return SystemFiles.fileChange("access", path.toString().isEmpty() ? "." : path.toString(), kind) >= 0;
  }

  public static boolean isReadable(Path path) {
    return access(path, 4);
  }

  public static boolean isWritable(Path path) {
    return access(path, 2);
  }

  public static boolean isExecutable(Path path) {
    return access(path, 1);
  }

  public static long size(Path path) throws IOException {
    return attributes(path).size();
  }

  public static boolean isSameFile(Path path, Path other) throws IOException {
    if (path.equals(other)) return true;
    return attributes(path).fileKey().equals(attributes(other).fileKey());
  }

  public static long mismatch(Path path, Path other) throws IOException {
    if (isSameFile(path, other)) return -1;
    byte[] first = readAllBytes(path), second = readAllBytes(other);
    int size = Math.min(first.length, second.length);
    for (int i = 0; i < size; i++) if (first[i] != second[i]) return i;
    return first.length == second.length ? -1 : size;
  }

  public static FileStore getFileStore(Path path) throws IOException {
    attributes(path);
    return new SystemStore(path);
  }

  public static String probeContentType(Path path) throws IOException {
    String name = path.toString();
    int dot = name.lastIndexOf('.');
    return dot < 0 || dot < name.lastIndexOf('/') ? null : ContentTypes.of(name.substring(dot + 1).toLowerCase());
  }

  // ---- Attributes ----

  public static <A extends BasicFileAttributes> A readAttributes(Path path, Class<A> type, LinkOption... options) throws IOException {
    if (type == null) throw new NullPointerException();
    return (A) (Object) attributes(path, options);
  }

  public static <V extends FileAttributeView> V getFileAttributeView(Path path, Class<V> type, LinkOption... options) {
    String name = type.equals(BasicFileAttributeView.class) ? "basic"
        : type.equals(PosixFileAttributeView.class) ? "posix"
        : type.equals(FileOwnerAttributeView.class) ? "owner" : null;
    return name == null ? null : (V) (Object) new SystemView(path, name, options);
  }

  private static Object attribute(SystemAttributes all, String view, String name) {
    switch (name) {
      case "lastModifiedTime":
        return all.lastModifiedTime();
      case "lastAccessTime":
        return all.lastAccessTime();
      case "creationTime":
        return all.creationTime();
      case "size":
        return Long.valueOf(all.size());
      case "isRegularFile":
        return all.isRegularFile();
      case "isDirectory":
        return all.isDirectory();
      case "isSymbolicLink":
        return all.isSymbolicLink();
      case "isOther":
        return all.isOther();
      case "fileKey":
        return all.fileKey();
      default:
    }
    if (view.equals("posix") || view.equals("unix") || view.equals("owner") && name.equals("owner")) {
      switch (name) {
        case "owner":
          return all.owner();
        case "group":
          return all.group();
        case "permissions":
          return all.permissions();
        default:
      }
    }
    if (view.equals("unix")) {
      switch (name) {
        case "mode":
          return all.number(SystemFiles.MODE);
        case "ino":
          return Long.valueOf(all.number(SystemFiles.NUMBER));
        case "dev":
          return Long.valueOf(all.number(SystemFiles.DEVICE));
        case "nlink":
          return all.number(SystemFiles.LINKS);
        case "uid":
          return all.number(SystemFiles.OWNER);
        case "gid":
          return all.number(SystemFiles.GROUP);
        case "ctime":
          return all.statusTime();
        default:
      }
    }
    return null;
  }

  private static final String[] BASIC = {"lastAccessTime", "lastModifiedTime", "size", "creationTime", "isSymbolicLink", "isRegularFile", "fileKey", "isOther", "isDirectory"};
  private static final String[] POSIX = {"permissions", "group", "owner"};
  private static final String[] UNIX = {"mode", "ino", "dev", "nlink", "uid", "gid", "ctime"};

  private static void addAll(Map<String, Object> found, SystemAttributes all, String view, String[] names) {
    for (String name : names) found.put(name, attribute(all, view, name));
  }

  public static Map<String, Object> readAttributes(Path path, String names, LinkOption... options) throws IOException {
    int colon = names.indexOf(':');
    String view = colon < 0 ? "basic" : names.substring(0, colon), list = names.substring(colon + 1);
    if (!view.equals("basic") && !view.equals("posix") && !view.equals("unix") && !view.equals("owner"))
      throw new UnsupportedOperationException("View '" + view + "' not available");
    if (list.isEmpty()) throw new IllegalArgumentException("No attributes specified");
    SystemAttributes all = attributes(path, options);
    Map<String, Object> found = new HashMap<String, Object>();
    for (String name : list.split(",")) {
      if (name.equals("*")) {
        if (!view.equals("owner")) addAll(found, all, view, BASIC);
        if (view.equals("posix") || view.equals("unix")) addAll(found, all, view, POSIX);
        if (view.equals("owner")) found.put("owner", all.owner());
        if (view.equals("unix")) addAll(found, all, view, UNIX);
        continue;
      }
      Object value = attribute(all, view, name);
      if (value == null) throw new IllegalArgumentException("'" + name + "' not recognized");
      found.put(name, value);
    }
    return found;
  }

  public static Object getAttribute(Path path, String name, LinkOption... options) throws IOException {
    if (name.indexOf('*') >= 0 || name.indexOf(',') >= 0) throw new IllegalArgumentException(name);
    return readAttributes(path, name, options).get(name.substring(name.indexOf(':') + 1));
  }

  public static Path setAttribute(Path path, String name, Object value, LinkOption... options) throws IOException {
    switch (name.substring(name.indexOf(':') + 1)) {
      case "lastModifiedTime":
        return setTimes(path, (FileTime) value, null);
      case "lastAccessTime":
        return setTimes(path, null, (FileTime) value);
      case "creationTime":
        return path;
      case "permissions":
        return setPosixFilePermissions(path, (Set<PosixFilePermission>) value);
      case "owner":
      case "group":
        return setOwner(path, (UserPrincipal) value);
      case "mode":
        return setMode(path, (Integer) value);
      default:
        throw new IllegalArgumentException("'" + name + "' not recognized");
    }
  }

  /** Sets the times that are not null. */
  public static Path setTimes(Path path, FileTime changed, FileTime used) throws IOException {
    FileTime first = changed == null ? used : changed, second = used == null ? changed : used;
    if (first == null) return path;
    Problem.check(
        SystemFiles.fileTimes(path.toString(), first.wholeSeconds(), changed == null ? -1 : first.partNanos(),
            second.wholeSeconds(), used == null ? -1 : second.partNanos()), path);
    return path;
  }

  public static FileTime getLastModifiedTime(Path path, LinkOption... options) throws IOException {
    return attributes(path, options).lastModifiedTime();
  }

  public static Path setLastModifiedTime(Path path, FileTime time) throws IOException {
    if (time == null) throw new NullPointerException();
    return setTimes(path, time, null);
  }

  public static UserPrincipal getOwner(Path path, LinkOption... options) throws IOException {
    return attributes(path, options).owner();
  }

  public static Path setOwner(Path path, UserPrincipal owner) throws IOException {
    if (!(owner instanceof Account)) throw new ProviderMismatchException();
    Account account = (Account) owner;
    Problem.check(SystemFiles.fileOwner(path.toString(), account.group ? -1 : account.number, account.group ? account.number : -1), path);
    return path;
  }

  public static Set<PosixFilePermission> getPosixFilePermissions(Path path, LinkOption... options) throws IOException {
    return attributes(path, options).permissions();
  }

  private static Path setMode(Path path, int mode) throws IOException {
    Problem.check(SystemFiles.fileChange("chmod", path.toString(), mode), path);
    return path;
  }

  public static Path setPosixFilePermissions(Path path, Set<PosixFilePermission> permissions) throws IOException {
    return setMode(path, PosixFilePermissions.mode(permissions));
  }

  private static void setAll(Path path, FileAttribute<?>[] attributes) throws IOException {
    for (FileAttribute<?> attribute : attributes) setAttribute(path, attribute.name(), attribute.value());
  }

  // ---- Making and removing ----

  public static Path createFile(Path path, FileAttribute<?>... attributes) throws IOException {
    int file = SystemFiles.fileOpen(path.toString(), "wx");
    Problem.check(file, path);
    SystemFiles.fileCall("close", file, 0);
    setAll(path, attributes);
    return path;
  }

  public static Path createDirectory(Path path, FileAttribute<?>... attributes) throws IOException {
    Problem.check(SystemFiles.fileChange("mkdir", path.toString(), 0777), path);
    setAll(path, attributes);
    return path;
  }

  public static Path createDirectories(Path path, FileAttribute<?>... attributes) throws IOException {
    if (isDirectory(path)) return path;
    Path parent = path.toAbsolutePath().getParent();
    if (parent != null && !isDirectory(parent)) createDirectories(parent, attributes);
    try {
      return createDirectory(path, attributes);
    } catch (FileAlreadyExistsException known) {
      if (!isDirectory(path)) throw known;
      return path;
    }
  }

  private static Path temporary(Path folder, String prefix, String suffix, FileAttribute<?>[] attributes, boolean isFolder) throws IOException {
    Path parent = folder == null ? Path.of(System.getProperty("java.io.tmpdir")) : folder;
    for (;;) {
      String number = "" + (1 + (int) (Math.random() * 999999999)) + (1000000000 + (int) (Math.random() * 999999999));
      Path name = Path.of((prefix == null ? "" : prefix) + number + (suffix == null ? isFolder ? "" : ".tmp" : suffix));
      if (name.getParent() != null) throw new IllegalArgumentException("Invalid prefix or suffix");
      Path path = parent.resolve(name);
      try {
        if (isFolder) createDirectory(path);
        else createFile(path);
      } catch (FileAlreadyExistsException taken) {
        continue;
      }
      setMode(path, isFolder ? 0700 : 0600);
      setAll(path, attributes);
      return path;
    }
  }

  public static Path createTempFile(Path folder, String prefix, String suffix, FileAttribute<?>... attributes) throws IOException {
    if (folder == null) throw new NullPointerException();
    return temporary(folder, prefix, suffix, attributes, false);
  }

  public static Path createTempFile(String prefix, String suffix, FileAttribute<?>... attributes) throws IOException {
    return temporary(null, prefix, suffix, attributes, false);
  }

  public static Path createTempDirectory(Path folder, String prefix, FileAttribute<?>... attributes) throws IOException {
    if (folder == null) throw new NullPointerException();
    return temporary(folder, prefix, null, attributes, true);
  }

  public static Path createTempDirectory(String prefix, FileAttribute<?>... attributes) throws IOException {
    return temporary(null, prefix, null, attributes, true);
  }

  public static Path createSymbolicLink(Path link, Path target, FileAttribute<?>... attributes) throws IOException {
    if (SystemFiles.filePair("symlink", target.toString(), link.toString()) < 0) throw Problem.of(SystemFiles.fileError(), link);
    return link;
  }

  public static Path createLink(Path link, Path existing) throws IOException {
    if (SystemFiles.filePair("link", existing.toString(), link.toString()) < 0)
      throw Problem.of(SystemFiles.fileError(), link, existing);
    return link;
  }

  public static Path readSymbolicLink(Path link) throws IOException {
    String target = SystemFiles.fileResolve("readlink", link.toString());
    if (target != null) return Path.of(target);
    String error = SystemFiles.fileError();
    if (error.equals("EINVAL")) throw new NotLinkException(link.toString());
    throw Problem.of(error, link);
  }

  public static void delete(Path path) throws IOException {
    if (SystemFiles.fileChange("remove", path.toString(), 0) >= 0) return;
    String error = SystemFiles.fileError();
    if (error.equals("ENOTEMPTY") || error.equals("EEXIST")) throw new DirectoryNotEmptyException(path.toString());
    throw Problem.of(error, path);
  }

  public static boolean deleteIfExists(Path path) throws IOException {
    try {
      delete(path);
      return true;
    } catch (NoSuchFileException none) {
      return false;
    }
  }

  private static boolean has(CopyOption[] options, CopyOption wanted) {
    for (CopyOption option : options) {
      if (option == null) throw new NullPointerException();
      if (option == wanted) return true;
    }
    return false;
  }

  /** Makes place for TARGET. Answers false if both paths lead to the same file. */
  private static boolean clear(Path source, Path target, boolean replaces) throws IOException {
    LinkOption[] here = {LinkOption.NOFOLLOW_LINKS};
    if (!exists(target, here)) return true;
    if (attributes(source, here).fileKey().equals(attributes(target, here).fileKey())) return false;
    if (!replaces) throw new FileAlreadyExistsException(target.toString());
    delete(target);
    return true;
  }

  public static Path copy(Path source, Path target, CopyOption... options) throws IOException {
    for (CopyOption option : options)
      if (option == StandardCopyOption.ATOMIC_MOVE) throw new UnsupportedOperationException("Unsupported copy option");
    LinkOption[] how = has(options, LinkOption.NOFOLLOW_LINKS) ? new LinkOption[] {LinkOption.NOFOLLOW_LINKS} : new LinkOption[0];
    SystemAttributes from = attributes(source, how);
    if (!clear(source, target, has(options, StandardCopyOption.REPLACE_EXISTING))) return target;
    if (from.isSymbolicLink()) return createSymbolicLink(target, readSymbolicLink(source));
    if (from.isDirectory()) createDirectory(target);
    else {
      try (InputStream in = newInputStream(source);
          OutputStream out = newOutputStream(target, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
        in.transferTo(out);
      }
    }
    setMode(target, from.mode());
    if (has(options, StandardCopyOption.COPY_ATTRIBUTES)) setTimes(target, from.lastModifiedTime(), from.lastAccessTime());
    return target;
  }

  public static Path move(Path source, Path target, CopyOption... options) throws IOException {
    boolean atomic = has(options, StandardCopyOption.ATOMIC_MOVE);
    attributes(source, LinkOption.NOFOLLOW_LINKS);
    if (!atomic && !clear(source, target, has(options, StandardCopyOption.REPLACE_EXISTING))) return target;
    if (SystemFiles.filePair("rename", source.toString(), target.toString()) >= 0) return target;
    String error = SystemFiles.fileError();
    if (!error.equals("EXDEV")) throw Problem.of(error, source, target);
    if (atomic) throw new AtomicMoveNotSupportedException(source.toString(), target.toString(), SystemFiles.reason(error));
    /* Another file system: the file goes there as a copy. */
    if (isDirectory(source, LinkOption.NOFOLLOW_LINKS) && names(source).length > 0) throw new DirectoryNotEmptyException(source.toString());
    copy(source, target, StandardCopyOption.COPY_ATTRIBUTES, LinkOption.NOFOLLOW_LINKS);
    delete(source);
    return target;
  }

  // ---- Streams ----

  private static boolean opens(OpenOption[] options, OpenOption wanted) {
    for (OpenOption option : options) {
      if (option == null) throw new NullPointerException();
      if (option == wanted) return true;
    }
    return false;
  }

  public static InputStream newInputStream(Path path, OpenOption... options) throws IOException {
    for (OpenOption option : options)
      if (option == StandardOpenOption.APPEND || option == StandardOpenOption.WRITE)
        throw new UnsupportedOperationException("'" + option + "' not allowed");
    int file = SystemFiles.fileOpen(path.toString(), "r");
    Problem.check(file, path);
    return new PathInput(path, file);
  }

  public static OutputStream newOutputStream(Path path, OpenOption... options) throws IOException {
    boolean plain = options.length == 0, append = opens(options, StandardOpenOption.APPEND);
    boolean fresh = opens(options, StandardOpenOption.CREATE_NEW), create = plain || fresh || opens(options, StandardOpenOption.CREATE);
    boolean empty = plain || opens(options, StandardOpenOption.TRUNCATE_EXISTING);
    if (opens(options, StandardOpenOption.READ)) throw new IllegalArgumentException("READ not allowed");
    if (append && empty) throw new IllegalArgumentException("APPEND + TRUNCATE_EXISTING not allowed");
    if (!create && !exists(path)) throw new NoSuchFileException(path.toString());
    int file = SystemFiles.fileOpen(path.toString(), fresh ? append ? "ax" : "wx" : append ? "a" : empty ? "w" : "c");
    Problem.check(file, path);
    return new PathOutput(path, file, append, opens(options, StandardOpenOption.DELETE_ON_CLOSE));
  }

  public static long copy(InputStream in, Path target, CopyOption... options) throws IOException {
    if (in == null) throw new NullPointerException();
    if (has(options, StandardCopyOption.REPLACE_EXISTING)) deleteIfExists(target);
    try (OutputStream out = newOutputStream(target, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
      return in.transferTo(out);
    }
  }

  public static long copy(Path source, OutputStream out) throws IOException {
    if (out == null) throw new NullPointerException();
    try (InputStream in = newInputStream(source)) {
      return in.transferTo(out);
    }
  }

  public static BufferedReader newBufferedReader(Path path, Charset charset) throws IOException {
    return new BufferedReader(new InputStreamReader(newInputStream(path), charset.newDecoder()));
  }

  public static BufferedReader newBufferedReader(Path path) throws IOException {
    return newBufferedReader(path, StandardCharsets.UTF_8);
  }

  public static BufferedWriter newBufferedWriter(Path path, Charset charset, OpenOption... options) throws IOException {
    return new BufferedWriter(new OutputStreamWriter(newOutputStream(path, options), charset.newEncoder()));
  }

  public static BufferedWriter newBufferedWriter(Path path, OpenOption... options) throws IOException {
    return newBufferedWriter(path, StandardCharsets.UTF_8, options);
  }

  // ---- Whole files ----

  public static byte[] readAllBytes(Path path) throws IOException {
    try (InputStream in = newInputStream(path)) {
      return in.readAllBytes();
    }
  }

  public static String readString(Path path) throws IOException {
    return readString(path, StandardCharsets.UTF_8);
  }

  public static String readString(Path path, Charset charset) throws IOException {
    return Encoding.strictText(readAllBytes(path), Encoding.of(charset));
  }

  public static List<String> readAllLines(Path path, Charset charset) throws IOException {
    try (BufferedReader reader = newBufferedReader(path, charset)) {
      List<String> lines = new ArrayList<String>();
      for (String line = reader.readLine(); line != null; line = reader.readLine()) lines.add(line);
      return lines;
    }
  }

  public static List<String> readAllLines(Path path) throws IOException {
    return readAllLines(path, StandardCharsets.UTF_8);
  }

  public static Path write(Path path, byte[] data, OpenOption... options) throws IOException {
    try (OutputStream out = newOutputStream(path, options)) {
      out.write(data, 0, data.length);
    }
    return path;
  }

  public static Path write(Path path, Iterable<? extends CharSequence> lines, Charset charset, OpenOption... options) throws IOException {
    try (BufferedWriter writer = newBufferedWriter(path, charset, options)) {
      for (CharSequence line : lines) {
        writer.write(line.toString());
        writer.newLine();
      }
    }
    return path;
  }

  public static Path write(Path path, Iterable<? extends CharSequence> lines, OpenOption... options) throws IOException {
    return write(path, lines, StandardCharsets.UTF_8, options);
  }

  public static Path writeString(Path path, CharSequence text, OpenOption... options) throws IOException {
    return writeString(path, text, StandardCharsets.UTF_8, options);
  }

  public static Path writeString(Path path, CharSequence text, Charset charset, OpenOption... options) throws IOException {
    return write(path, Encoding.bytes(text.toString(), Encoding.of(charset), true), options);
  }

  // ---- Folders ----

  public static DirectoryStream<Path> newDirectoryStream(Path folder) throws IOException {
    return new FolderStream(folder, names(folder), null);
  }

  public static DirectoryStream<Path> newDirectoryStream(Path folder, String glob) throws IOException {
    if (glob.equals("*")) return newDirectoryStream(folder);
    PathMatcher matcher = folder.getFileSystem().getPathMatcher("glob:" + glob);
    return new FolderStream(folder, names(folder), entry -> matcher.matches(entry.getFileName()));
  }

  public static DirectoryStream<Path> newDirectoryStream(Path folder, DirectoryStream.Filter<? super Path> filter) throws IOException {
    if (filter == null) throw new NullPointerException();
    return new FolderStream(folder, names(folder), filter);
  }

  public static Stream<Path> list(Path folder) throws IOException {
    String[] names = names(folder);
    return Stream.iterate(0, i -> i < names.length, i -> i + 1).map(i -> folder.resolve(names[i]));
  }

  public static Stream<Path> walk(Path start, int depth, FileVisitOption... options) throws IOException {
    TreeCursor cursor = new TreeCursor(start, depth, options);
    return Stream.iterate(cursor, c -> c.more(), c -> c).map(c -> c.take()).onClose(() -> cursor.close());
  }

  public static Stream<Path> walk(Path start, FileVisitOption... options) throws IOException {
    return walk(start, Integer.MAX_VALUE, options);
  }

  public static Stream<Path> find(Path start, int depth, BiPredicate<Path, BasicFileAttributes> matcher, FileVisitOption... options) throws IOException {
    TreeCursor cursor = new TreeCursor(start, depth, options);
    return Stream.iterate(cursor, c -> c.more(), c -> c)
        .map(c -> {
          boolean fits = matcher.test(c.path(), c.attributes());
          Path path = c.take();
          return fits ? path : null;
        })
        .filter(path -> path != null)
        .onClose(() -> cursor.close());
  }

  public static Stream<String> lines(Path path, Charset charset) throws IOException {
    BufferedReader reader = newBufferedReader(path, charset);
    return reader.lines().onClose(() -> {
      try {
        reader.close();
      } catch (IOException error) {
        throw new java.io.UncheckedIOException(error);
      }
    });
  }

  public static Stream<String> lines(Path path) throws IOException {
    return lines(path, StandardCharsets.UTF_8);
  }

  private static FileVisitResult visit(Path path, int depth, boolean follows, FileVisitor<? super Path> visitor, List<Object> above) throws IOException {
    SystemAttributes attributes;
    try {
      attributes = (SystemAttributes) TreeCursor.look(path, follows);
    } catch (IOException error) {
      return visitor.visitFileFailed(path, error);
    }
    if (depth == 0 || !attributes.isDirectory()) return visitor.visitFile(path, attributes);
    if (follows && above.contains(attributes.fileKey())) return visitor.visitFileFailed(path, new FileSystemLoopException(path.toString()));
    String[] names;
    try {
      names = names(path);
    } catch (IOException error) {
      return visitor.visitFileFailed(path, error);
    }
    FileVisitResult result = visitor.preVisitDirectory(path, attributes);
    if (result != FileVisitResult.CONTINUE) return result == FileVisitResult.SKIP_SUBTREE ? FileVisitResult.CONTINUE : result;
    above.add(attributes.fileKey());
    for (String name : names) {
      result = visit(path.resolve(name), depth - 1, follows, visitor, above);
      if (result == FileVisitResult.TERMINATE) return result;
      if (result == FileVisitResult.SKIP_SIBLINGS) break;
    }
    above.remove(above.size() - 1);
    return visitor.postVisitDirectory(path, null);
  }

  public static Path walkFileTree(Path start, Set<FileVisitOption> options, int depth, FileVisitor<? super Path> visitor) throws IOException {
    if (depth < 0) throw new IllegalArgumentException("'maxDepth' is negative");
    visit(start, depth, options.contains(FileVisitOption.FOLLOW_LINKS), visitor, new ArrayList<Object>());
    return start;
  }

  public static Path walkFileTree(Path start, FileVisitor<? super Path> visitor) throws IOException {
    visit(start, Integer.MAX_VALUE, false, visitor, new ArrayList<Object>());
    return start;
  }
}
