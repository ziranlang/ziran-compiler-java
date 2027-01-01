package java.nio.file;

import java.io.IOException;
import java.io.SystemFiles;

/** The exceptions for the errors of the system. */
class Problem {
  static IOException of(String error, Path path) {
    return of(error, path, null);
  }

  static IOException of(String error, Path path, Path other) {
    String file = path == null ? null : path.toString(), second = other == null ? null : other.toString();
    switch (error) {
      case "ENOENT":
        return new NoSuchFileException(file, second, null);
      case "EEXIST":
        return new FileAlreadyExistsException(file, second, null);
      case "EACCES":
        return new AccessDeniedException(file, second, null);
      case "ELOOP":
        return new FileSystemException(file, second, SystemFiles.reason(error) + " or unable to access attributes of symbolic link");
      default:
        return new FileSystemException(file, second, SystemFiles.reason(error));
    }
  }

  /** Throws the last error if RESULT tells one. */
  static void check(double result, Path path) throws IOException {
    if (result < 0) throw of(SystemFiles.fileError(), path);
  }
}
