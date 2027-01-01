package java.nio.file.attribute;

import java.util.EnumSet;
import java.util.Set;

public final class PosixFilePermissions {
  private PosixFilePermissions() {}

  /** The bits of a mode, where the first permission is the highest one. */
  public static int mode(Set<PosixFilePermission> permissions) {
    int mode = 0;
    for (PosixFilePermission one : PosixFilePermission.values()) if (permissions.contains(one)) mode |= 256 >> one.ordinal();
    return mode;
  }

  public static Set<PosixFilePermission> of(int mode) {
    EnumSet<PosixFilePermission> permissions = EnumSet.noneOf(PosixFilePermission.class);
    for (PosixFilePermission one : PosixFilePermission.values())
      if ((mode & 256 >> one.ordinal()) != 0) permissions.add(one);
    return permissions;
  }

  public static String toString(Set<PosixFilePermission> permissions) {
    int mode = mode(permissions);
    StringBuilder text = new StringBuilder();
    for (int i = 0; i < 9; i++) text.append((mode & 256 >> i) != 0 ? "rwxrwxrwx".charAt(i) : '-');
    return text.toString();
  }

  public static Set<PosixFilePermission> fromString(String text) {
    if (text.length() != 9) throw new IllegalArgumentException("Invalid mode");
    int mode = 0;
    for (int i = 0; i < 9; i++) {
      if (text.charAt(i) == "rwxrwxrwx".charAt(i)) mode |= 256 >> i;
      else if (text.charAt(i) != '-') throw new IllegalArgumentException("Invalid mode");
    }
    return of(mode);
  }

  public static FileAttribute<Set<PosixFilePermission>> asFileAttribute(Set<PosixFilePermission> permissions) {
    Set<PosixFilePermission> kept = of(mode(permissions));
    return new FileAttribute<Set<PosixFilePermission>>() {
      public String name() {
        return "posix:permissions";
      }

      public Set<PosixFilePermission> value() {
        return kept;
      }
    };
  }
}
