package java.nio.file;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.io.SystemFiles;

/** The file system that holds a path, as /proc/mounts tells it. */
class SystemStore extends FileStore {
  private final Path path;
  private String name = "", type = "", place = "", options = "";

  SystemStore(Path path) {
    this.path = path;
    String file = path.toAbsolutePath().normalize().toString();
    try (BufferedReader mounts = new BufferedReader(new FileReader("/proc/mounts"))) {
      for (String line = mounts.readLine(); line != null; line = mounts.readLine()) {
        String[] parts = line.split(" ");
        String at = parts[1].equals("/") ? "" : parts[1];
        if (parts[1].length() >= place.length() && (file.equals(at) || file.startsWith(at + "/"))) {
          name = parts[0];
          place = parts[1];
          type = parts[2];
          options = parts[3];
        }
      }
    } catch (IOException none) {
      // A system without this table has no names for them.
    }
  }

  public String name() {
    return name;
  }

  public String type() {
    return type;
  }

  public boolean isReadOnly() {
    return options.equals("ro") || options.startsWith("ro,");
  }

  private long space(int kind) throws IOException {
    double[] space = SystemFiles.fileSpace(path.toString());
    if (space == null) throw Problem.of(SystemFiles.fileError(), path);
    return (long) space[kind];
  }

  public long getTotalSpace() throws IOException {
    return space(0);
  }

  public long getUnallocatedSpace() throws IOException {
    return space(1);
  }

  public long getUsableSpace() throws IOException {
    return space(2);
  }

  public long getBlockSize() throws IOException {
    return space(3);
  }

  public String toString() {
    return place + " (" + name + ")";
  }
}
