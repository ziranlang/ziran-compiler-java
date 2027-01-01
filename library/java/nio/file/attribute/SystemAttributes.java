package java.nio.file.attribute;

import java.io.SystemFiles;
import java.util.Set;

/** What the system tells about a file. */
public class SystemAttributes implements PosixFileAttributes {
  private final double[] status;

  public SystemAttributes(double[] status) {
    this.status = status;
  }

  public int mode() {
    return (int) status[SystemFiles.MODE] & 07777;
  }

  public int number(int place) {
    return (int) status[place];
  }

  private FileTime time(int place) {
    return FileTime.at(status[place], status[place + 1]);
  }

  public FileTime lastModifiedTime() {
    return time(SystemFiles.CHANGED);
  }

  public FileTime lastAccessTime() {
    return time(SystemFiles.USED);
  }

  public FileTime statusTime() {
    return time(SystemFiles.STATUS);
  }

  /** The system keeps no such time everywhere, so this is the one of the last change. */
  public FileTime creationTime() {
    return lastModifiedTime();
  }

  public boolean isRegularFile() {
    return SystemFiles.isFile(status);
  }

  public boolean isDirectory() {
    return SystemFiles.isFolder(status);
  }

  public boolean isSymbolicLink() {
    return SystemFiles.isLink(status);
  }

  public boolean isOther() {
    return !isRegularFile() && !isDirectory() && !isSymbolicLink();
  }

  public long size() {
    return (long) status[SystemFiles.SIZE];
  }

  public Object fileKey() {
    return "(dev=" + Long.toHexString((long) status[SystemFiles.DEVICE]) + ",ino=" + (long) status[SystemFiles.NUMBER] + ")";
  }

  public UserPrincipal owner() {
    return Account.of((int) status[SystemFiles.OWNER], false);
  }

  public GroupPrincipal group() {
    return Account.of((int) status[SystemFiles.GROUP], true);
  }

  public Set<PosixFilePermission> permissions() {
    return PosixFilePermissions.of(mode());
  }
}
