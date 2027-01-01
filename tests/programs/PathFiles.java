import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.io.*;
public class PathFiles {
  public static void main(String[] x) throws Exception {
    Path d = Files.createTempDirectory("zx");
    Path f = d.resolve("a.txt");
    Files.write(f, "one\ntwo\n".getBytes(StandardCharsets.UTF_8));
    Files.writeString(f, "three\n", StandardOpenOption.APPEND);
    System.out.println(Files.readAllLines(f) + " " + Files.exists(f) + Files.size(f)
        + " " + f.getFileName() + Files.readString(f).length());
    try (BufferedWriter w = Files.newBufferedWriter(d.resolve("b.txt"))) {
      w.write("hey");
    }
    try (BufferedReader r = Files.newBufferedReader(d.resolve("b.txt"))) {
      System.out.println(r.readLine());
    }
    Files.createDirectories(d.resolve("c/d"));
    Files.copy(f, d.resolve("c/a.txt"), StandardCopyOption.REPLACE_EXISTING);
    List<String> names = new ArrayList<>();
    try (DirectoryStream<Path> s = Files.newDirectoryStream(d)) {
      for (Path p : s)
        names.add(p.getFileName().toString());
    }
    Collections.sort(names);
    System.out.println(names + " " + Files.isDirectory(d)
        + Paths.get("a", "b", "..", "c").normalize() + " "
        + Path.of("/x/y/z.txt").getParent());
    try (java.util.stream.Stream<Path> w = Files.walk(d)) {
      System.out.println(w.count());
    }
    Files.delete(f);
    System.out.println(Files.notExists(f));
    try {
      Files.readAllLines(f);
    } catch (NoSuchFileException e) {
      System.out.println("none " + e.getMessage().equals(f.toString()));
    }
  }
}
