package java.io;

/** The files of the system. A call that fails gives a number below 0 or null, and then
 * fileError() has the name of the error, such as ENOENT. */
public class SystemFiles {
  /** The places of a status: type and rights, size, times in seconds and parts, and who has it. */
  public static final int MODE = 0, SIZE = 1, CHANGED = 2, USED = 4, STATUS = 6, DEVICE = 8, NUMBER = 9, OWNER = 10, GROUP = 11, LINKS = 12;

  public static native String fileError();

  public static native int fileOpen(String path, String flags);

  public static native int fileRead(int file, byte[] target, int start, int count, double position);

  public static native int fileWrite(int file, byte[] data, int start, int count, double position);

  public static native double fileCall(String call, int file, double size);

  public static native double[] fileStatus(String path, boolean follow);

  public static native double[] fileOpenStatus(int file);

  public static native String[] fileNames(String path);

  public static native double fileChange(String call, String path, int mode);

  public static native double filePair(String call, String path, String other);

  public static native String fileResolve(String call, String path);

  public static native double fileTimes(String path, double changed, double changedNanos, double used, double usedNanos);

  public static native double fileOwner(String path, int user, int group);

  /** All, free and usable bytes of the file system that holds a path, and those of a block. */
  public static native double[] fileSpace(String path);

  public static boolean isFolder(double[] status) {
    return status != null && ((int) status[MODE] & 0170000) == 0040000;
  }

  public static boolean isFile(double[] status) {
    return status != null && ((int) status[MODE] & 0170000) == 0100000;
  }

  public static boolean isLink(double[] status) {
    return status != null && ((int) status[MODE] & 0170000) == 0120000;
  }

  /** What the system says about an error. */
  public static String reason(String error) {
    switch (error) {
      case "ENOENT":
        return "No such file or directory";
      case "EACCES":
        return "Permission denied";
      case "EPERM":
        return "Operation not permitted";
      case "EISDIR":
        return "Is a directory";
      case "ENOTDIR":
        return "Not a directory";
      case "ENOTEMPTY":
        return "Directory not empty";
      case "EEXIST":
        return "File exists";
      case "EROFS":
        return "Read-only file system";
      case "ENOSPC":
        return "No space left on device";
      case "EBADF":
        return "Bad file descriptor";
      case "EINVAL":
        return "Invalid argument";
      case "ELOOP":
        return "Too many levels of symbolic links";
      case "ENAMETOOLONG":
        return "File name too long";
      case "EMFILE":
        return "Too many open files";
      case "EXDEV":
        return "Invalid cross-device link";
      case "EBUSY":
        return "Device or resource busy";
      case "EFBIG":
        return "File too large";
      case "EPIPE":
        return "Broken pipe";
      case "ETXTBSY":
        return "Text file busy";
      case "EIO":
        return "Input/output error";
      case "ENXIO":
        return "No such device or address";
      default:
        return error;
    }
  }
}
