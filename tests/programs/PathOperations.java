import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.*;

public class PathOperations {
  interface Act {
    Object run() throws Exception;
  }
  static void t(String name, Act act) {
    String out;
    try {
      Object v = act.run();
      out = v instanceof Object[] ? Arrays.toString((Object[]) v) : "" + v;
    } catch (Exception e) {
      out = e.getClass().getName() + ": " + e.getMessage();
    }
    System.out.println(name + " " + out.replace(root, "@"));
  }
  static String root = "@@";
  public static void main(String[] a) throws Exception {
    for (String s : new String[] {
             "/a/b/../c/./d.txt", "a//b/", "/", "", "..", "../../x", "a", "/a/b"}) {
      Path p = Path.of(s);
      t("p " + s,
          ()
              -> p + "|" + p.getFileName() + "|" + p.getParent() + "|" + p.getRoot()
              + "|" + p.getNameCount() + "|" + p.normalize() + "|" + p.isAbsolute());
      t("names", () -> {
        List<String> n = new ArrayList<>();
        for (Path q : p)
          n.add(q.toString());
        return n;
      });
      t("resolve",
          ()
              -> p.resolve("k") + " " + p.resolve("/r") + " " + p.resolveSibling("s")
              + " " + p.resolve(""));
      t("starts",
          ()
              -> p.startsWith("/a") + " " + p.startsWith("a") + " " + p.endsWith("b")
              + " " + p.endsWith("c/./d.txt") + " " + p.endsWith("/a/b"));
    }
    t("sub", () -> Path.of("/a/b/c/d").subpath(1, 3));
    t("sub bad", () -> Path.of("/a/b/c/d").subpath(3, 3));
    t("name bad", () -> Path.of("/a").getName(1));
    t("nul", () -> Path.of("a\0b"));
    String[][] rel = {{"/a/b", "/a/c/d"}, {"a", "a/b"}, {"a/b", "a"}, {"", "x"},
        {"/a", "b"}, {"a/../b", "c"}, {"../a", "b"}, {"x", "x"}, {"/", "/q/w"},
        {"a/b/c", "../z"}};
    for (String[] r : rel)
      t("rel " + r[0] + " " + r[1], () -> Paths.get(r[0]).relativize(Paths.get(r[1])));
    t("get", () -> Paths.get("a", "b", "", "c/d") + " " + Paths.get("", "x"));
    t("compare",
        ()
            -> Path.of("a").compareTo(Path.of("c")) + " "
            + Path.of("a").equals(Path.of("a")) + " "
            + new HashSet<>(List.of(Path.of("q"), Path.of("w")))
                .contains(Path.of("q")));
    FileSystem fs = FileSystems.getDefault();
    t("fs",
        ()
            -> fs.getSeparator() + fs.isOpen() + fs.isReadOnly() + " "
            + new TreeSet<>(fs.supportedFileAttributeViews()).contains("posix"));
    String[][] globs = {{"*.txt", "a.txt"}, {"*.txt", "d/a.txt"}, {"**.txt", "d/a.txt"},
        {"*.{txt,md}", "x.md"}, {"[a-c]?.j", "bz.j"}, {"[!a-c]?.j", "bz.j"},
        {"a\\*b", "a*b"}, {"**/x", "a/b/x"}, {"{a,b*}", "bcd"}, {"[-x]", "-"},
        {"a.b", "aXb"}};
    for (String[] g : globs)
      t("glob " + g[0] + " " + g[1],
          () -> fs.getPathMatcher("glob:" + g[0]).matches(Path.of(g[1])));
    t("regex", () -> fs.getPathMatcher("regex:a+b").matches(Path.of("aaab")));
    t("glob bad", () -> fs.getPathMatcher("glob:{a"));
    t("glob kind", () -> fs.getPathMatcher("none:a"));
    t("glob none", () -> fs.getPathMatcher("a"));

    Path dir = Files.createTempDirectory("zxn");
    root = dir.toString();
    Path f = dir.resolve("one.txt");
    t("write", () -> Files.writeString(f, "h\u00e9llo\nworld\r\nlast"));
    t("size",
        ()
            -> Files.size(f) + " " + Files.exists(f) + Files.isRegularFile(f)
            + Files.isDirectory(f) + Files.notExists(f) + Files.isReadable(f)
            + Files.isWritable(f) + Files.isExecutable(f) + Files.isHidden(f));
    t("lines", () -> Files.readAllLines(f));
    t("read", () -> Files.readString(f).length() + " " + Files.readAllBytes(f).length);
    t("latin", () -> Files.readString(f, StandardCharsets.ISO_8859_1).length());
    t("stream", () -> {
      try (Stream<String> l = Files.lines(f)) {
        return l.map(String::toUpperCase).collect(Collectors.joining("+"));
      }
    });
    t("append", () -> {
      Files.write(f, List.of("x", "y"), StandardOpenOption.APPEND);
      return Files.size(f);
    });
    t("create new", () -> Files.write(f, new byte[1], StandardOpenOption.CREATE_NEW));
    t("no file",
        () -> Files.write(dir.resolve("none"), new byte[1], StandardOpenOption.WRITE));
    t("into", () -> {
      Path o = dir.resolve("over");
      Files.writeString(o, "123456");
      Files.writeString(o, "ab", StandardOpenOption.WRITE);
      return Files.readString(o);
    });
    t("bad opts",
        ()
            -> Files.newOutputStream(
                f, StandardOpenOption.APPEND, StandardOpenOption.TRUNCATE_EXISTING));
    t("bad in", () -> Files.newInputStream(f, StandardOpenOption.WRITE));
    t("missing", () -> Files.readString(dir.resolve("nope")));
    t("missing size", () -> Files.size(dir.resolve("nope")));
    t("read dir", () -> Files.readAllBytes(dir));
    t("malformed", () -> {
      Files.write(dir.resolve("bad"), new byte[] {65, (byte) 0xff, 66});
      return Files.readString(dir.resolve("bad"));
    });
    t("malformed lines", () -> Files.readAllLines(dir.resolve("bad")));
    t("bad file", () -> Files.createFile(f));
    t("mkdir twice", () -> Files.createDirectory(dir));
    t("mkdirs", () -> Files.createDirectories(dir.resolve("a/b/c")));
    t("mkdirs again", () -> Files.createDirectories(dir.resolve("a/b")));
    t("mkdirs file", () -> Files.createDirectories(f));
    t("mkdir deep", () -> Files.createDirectory(dir.resolve("q/w")));
    t("copy", () -> Files.copy(f, dir.resolve("a/two.txt")));
    t("copy again", () -> Files.copy(f, dir.resolve("a/two.txt")));
    t("copy replace",
        ()
            -> Files.copy(f, dir.resolve("a/two.txt"),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.COPY_ATTRIBUTES));
    t("same time",
        ()
            -> Files.getLastModifiedTime(f).toMillis()
            == Files.getLastModifiedTime(dir.resolve("a/two.txt")).toMillis());
    t("copy in",
        ()
            -> Files.copy(
                new ByteArrayInputStream(new byte[2000]), dir.resolve("a/b/in")));
    t("copy out", () -> {
      ByteArrayOutputStream o = new ByteArrayOutputStream();
      return Files.copy(f, o) + " " + o.size();
    });
    t("copy none", () -> Files.copy(dir.resolve("nope"), dir.resolve("z")));
    t("copy dir over",
        () -> Files.copy(f, dir.resolve("a"), StandardCopyOption.REPLACE_EXISTING));
    t("move",
        () -> Files.move(dir.resolve("a/two.txt"), dir.resolve("a/b/c/three.txt")));
    t("move same", () -> Files.move(f, f));
    t("move over", () -> Files.move(dir.resolve("a/b/in"), f));
    t("move none", () -> Files.move(dir.resolve("nope"), dir.resolve("z")));
    t("delete full", () -> {
      Files.delete(dir.resolve("a"));
      return 1;
    });
    t("delete none", () -> {
      Files.delete(dir.resolve("nope"));
      return 1;
    });
    t("delete if",
        ()
            -> Files.deleteIfExists(dir.resolve("nope")) + " "
            + Files.deleteIfExists(dir.resolve("bad")));
    t("link", () -> Files.createSymbolicLink(dir.resolve("ln"), Path.of("a/b")));
    t("link read",
        ()
            -> Files.readSymbolicLink(dir.resolve("ln")) + " "
            + Files.isSymbolicLink(dir.resolve("ln"))
            + Files.isDirectory(dir.resolve("ln"))
            + Files.isDirectory(dir.resolve("ln"), LinkOption.NOFOLLOW_LINKS));
    t("link no", () -> Files.readSymbolicLink(f));
    t("real",
        () -> dir.resolve("ln/../b/./c").toRealPath().toString().endsWith("/a/b/c"));
    t("real none", () -> dir.resolve("nope").toRealPath());
    t("same",
        ()
            -> Files.isSameFile(dir.resolve("ln"), dir.resolve("a/b")) + " "
            + Files.isSameFile(f, dir));
    t("hard", () -> {
      Files.createLink(dir.resolve("hard"), f);
      return Files.isSameFile(f, dir.resolve("hard")) + " "
          + Files.getAttribute(f, "unix:nlink");
    });
    t("mismatch",
        ()
            -> Files.mismatch(f, dir.resolve("hard")) + " "
            + Files.mismatch(f, dir.resolve("over")));
    t("list", () -> {
      try (Stream<Path> s = Files.list(dir)) {
        return s.map(p -> p.getFileName().toString())
            .sorted()
            .collect(Collectors.toList());
      }
    });
    t("list file", () -> Files.list(f));
    t("list none", () -> Files.list(dir.resolve("nope")));
    t("dirs", () -> {
      List<String> n = new ArrayList<>();
      try (DirectoryStream<Path> d = Files.newDirectoryStream(dir, "*.{txt,md}")) {
        for (Path p : d)
          n.add(p.getFileName().toString());
      }
      Collections.sort(n);
      return n;
    });
    t("dirs filter", () -> {
      List<String> n = new ArrayList<>();
      try (DirectoryStream<Path> d =
               Files.newDirectoryStream(dir, p -> Files.isDirectory(p))) {
        for (Path p : d)
          n.add(p.getFileName().toString());
      }
      Collections.sort(n);
      return n;
    });
    t("dirs twice", () -> {
      try (DirectoryStream<Path> d = Files.newDirectoryStream(dir)) {
        d.iterator();
        return d.iterator();
      }
    });
    t("walk", () -> {
      try (Stream<Path> s = Files.walk(dir)) {
        return s.map(p -> dir.relativize(p).toString())
            .sorted()
            .collect(Collectors.joining(","));
      }
    });
    t("walk 1", () -> {
      try (Stream<Path> s = Files.walk(dir, 1)) {
        return s.count();
      }
    });
    t("walk links", () -> {
      try (Stream<Path> s = Files.walk(dir, FileVisitOption.FOLLOW_LINKS)) {
        return s.map(p -> dir.relativize(p).toString())
            .sorted()
            .collect(Collectors.joining(","));
      }
    });
    t("walk none", () -> Files.walk(dir.resolve("nope")));
    t("find", () -> {
      try (Stream<Path> s = Files.find(dir, 9,
               (p, at) -> at.isRegularFile() && p.toString().endsWith(".txt"))) {
        return s.map(p -> dir.relativize(p).toString())
            .sorted()
            .collect(Collectors.toList());
      }
    });
    StringBuilder log = new StringBuilder();
    t("tree", () -> Files.walkFileTree(dir, new SimpleFileVisitor<Path>() {
      @Override
      public FileVisitResult preVisitDirectory(Path d, BasicFileAttributes at) {
        if (d.endsWith("c"))
          return FileVisitResult.SKIP_SUBTREE;
        log.append("+");
        return FileVisitResult.CONTINUE;
      }
      @Override
      public FileVisitResult visitFile(Path p, BasicFileAttributes at) {
        log.append(at.isSymbolicLink() ? "l" : "f");
        return FileVisitResult.CONTINUE;
      }
      @Override
      public FileVisitResult postVisitDirectory(Path d, IOException e) {
        log.append("-");
        return FileVisitResult.CONTINUE;
      }
    }));
    t("log", () -> {
      char[] c = log.toString().toCharArray();
      Arrays.sort(c);
      return new String(c);
    });
    t("tree none",
        () -> Files.walkFileTree(dir.resolve("nope"), new SimpleFileVisitor<Path>() {
        }));
    BasicFileAttributes at = Files.readAttributes(f, BasicFileAttributes.class);
    t("attr",
        ()
            -> at.size() + " " + at.isRegularFile() + at.isDirectory() + at.isOther()
            + at.isSymbolicLink());
    t("times", () -> {
      Files.setLastModifiedTime(f, FileTime.fromMillis(1234567890123L));
      return Files.getLastModifiedTime(f) + " "
          + Files.getLastModifiedTime(f).toMillis() + " " + f.toFile().lastModified();
    });
    t("time texts",
        ()
            -> FileTime.fromMillis(0) + " " + FileTime.fromMillis(-1) + " "
            + FileTime.from(100, TimeUnit.DAYS) + " "
            + FileTime.from(5, TimeUnit.NANOSECONDS) + " "
            + FileTime.from(1, TimeUnit.HOURS).to(TimeUnit.MINUTES) + " "
            + FileTime.fromMillis(951782400000L));
    t("time compare",
        ()
            -> FileTime.fromMillis(5).compareTo(FileTime.fromMillis(6)) + " "
            + FileTime.fromMillis(5).equals(FileTime.fromMillis(5)) + " "
            + FileTime.fromMillis(99).toInstant());
    t("perms", () -> {
      Files.setPosixFilePermissions(f, PosixFilePermissions.fromString("rw-r-----"));
      return PosixFilePermissions.toString(Files.getPosixFilePermissions(f)) + " "
          + Files.getPosixFilePermissions(f).size();
    });
    t("perms make", () -> {
      Path p = Files.createFile(dir.resolve("p"),
          PosixFilePermissions.asFileAttribute(
              PosixFilePermissions.fromString("rwx------")));
      return PosixFilePermissions.toString(
                 Files.readAttributes(p, PosixFileAttributes.class).permissions())
          + Files.isExecutable(p);
    });
    t("perms bad", () -> PosixFilePermissions.fromString("rwxrw"));
    t("owner",
        ()
            -> Files.getOwner(f).getName().equals(System.getProperty("user.name")) + " "
            + Files.getOwner(f).equals(Files.getOwner(dir)));
    t("map",
        ()
            -> new TreeMap<>(Files.readAttributes(f, "size,isDirectory")) + " "
            + Files.getAttribute(f, "size") + " " + Files.readAttributes(f, "*").size()
            + " " + Files.readAttributes(f, "posix:*").size());
    t("map bad", () -> Files.readAttributes(f, "what"));
    t("view",
        ()
            -> Files.getFileAttributeView(f, BasicFileAttributeView.class).name()
            + Files.getFileAttributeView(f, PosixFileAttributeView.class)
                .readAttributes()
                .size());
    t("temp", () -> {
      Path p = Files.createTempFile(dir, "pre", ".end");
      String n = p.getFileName().toString();
      return n.startsWith("pre") + "" + n.endsWith(".end") + Files.size(p)
          + PosixFilePermissions.toString(Files.getPosixFilePermissions(p));
    });
    t("temp null", () -> {
      Path p = Files.createTempFile(null, null);
      String n = p.getFileName().toString();
      Files.delete(p);
      return n.endsWith(".tmp");
    });
    t("type",
        ()
            -> Files.probeContentType(Path.of("a.txt"))
            + Files.probeContentType(Path.of("a.png"))
            + Files.probeContentType(Path.of("none")));
    t("reader", () -> {
      try (BufferedReader r = Files.newBufferedReader(f);
          BufferedWriter w = Files.newBufferedWriter(dir.resolve("w"))) {
        w.write(r.readLine());
        w.newLine();
      }
      return Files.readString(dir.resolve("w")).trim();
    });
    t("file",
        ()
            -> dir.resolve("x").toFile().getName() + " "
            + new File("a/b").toPath().getFileName() + " " + dir.toUri().getScheme());
    t("on close", () -> {
      Path p = dir.resolve("gone");
      try (OutputStream o = Files.newOutputStream(p, StandardOpenOption.CREATE,
               StandardOpenOption.WRITE, StandardOpenOption.DELETE_ON_CLOSE)) {
        o.write(1);
      }
      return Files.exists(p);
    });
    t("gone", () -> Files.exists(dir));
  }
}
