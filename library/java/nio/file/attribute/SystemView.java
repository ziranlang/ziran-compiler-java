package java.nio.file.attribute;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Set;

/** The attributes of one file, which this reads and sets each time. */
public class SystemView implements PosixFileAttributeView {
  private final Path path;
  private final LinkOption[] options;
  private final String name;

  public SystemView(Path path, String name, LinkOption[] options) {
    this.path = path;
    this.name = name;
    this.options = options;
  }

  public String name() {
    return name;
  }

  public PosixFileAttributes readAttributes() throws IOException {
    return Files.attributes(path, options);
  }

  public void setTimes(FileTime changed, FileTime used, FileTime created) throws IOException {
    Files.setTimes(path, changed, used);
  }

  public UserPrincipal getOwner() throws IOException {
    return readAttributes().owner();
  }

  public void setOwner(UserPrincipal owner) throws IOException {
    Files.setOwner(path, owner);
  }

  public void setGroup(GroupPrincipal group) throws IOException {
    Files.setOwner(path, group);
  }

  public void setPermissions(Set<PosixFilePermission> permissions) throws IOException {
    Files.setPosixFilePermissions(path, permissions);
  }
}
