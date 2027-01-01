#include <stdio.h>
#include <string.h>
#include <ziran_value.h>

/* The native methods of java.io.SystemFiles: files of the system, through the process
 * service of the runner. A call that fails gives a number below 0 or null, and keeps
 * the name of the error, such as ENOENT. */

static char error_name[32];

static zx_value text(const char *value) {
  return zxv_string(value);
}

/* The answer of the service, or undefined if it failed. */
static zx_value asked(zx_value request) {
  zx_value reply = zxv_call1(zxv_value_service("process"), request);
  zx_value error = zxv_get(reply, text("error"));
  error_name[0] = 0;
  if (!zxv_truth(error)) {
    return zxv_get(reply, text("value"));
  }
  char *name = zxv_utf8(zxv_get(error, text("code")));
  snprintf(error_name, sizeof error_name, "%s", name);
  free(name);
  return zxv_undefined();
}

static double number_or_error(zx_value value) {
  return error_name[0] ? -1 : zxv_is_number(value) ? zxv_as_number(value) : 0;
}

zx_value java_fileError(void) {
  return text(error_name);
}

/* Opens PATH and returns its descriptor. FLAGS are those of fopen with "x" for a new
 * file, or "c" to read, write and create without emptying the file. */
double java_fileOpen(zx_value path, zx_value flags) {
  if (zxv_equal(flags, text("c"))) {
    zx_value bits = asked(zxv_record("file", text("constants")));
    flags = zxv_number((int)zxv_as_number(zxv_get(bits, text("O_RDWR"))) |
                       (int)zxv_as_number(zxv_get(bits, text("O_CREAT"))));
  }
  return number_or_error(
      asked(zxv_record("file", text("open"), "path", path, "flags", flags)));
}

/* Reads into signed bytes from a position, or from where the file is at -1. */
double java_fileRead(int file, zx_value target, int start, int count, double position) {
  zx_value bytes =
      asked(zxv_record("file", text("fd:read"), "fd", zxv_number(file), "length",
                       zxv_number(count), "position", zxv_number(position)));
  if (error_name[0]) {
    return -1;
  }
  int size = zxv_length(bytes);
  for (int i = 0; i < size; i++) {
    int value = (int)zxv_as_number(zxv_get(bytes, zxv_number(i)));
    zxv_set(target, zxv_number(start + i),
            zxv_number(value > 127 ? value - 256 : value));
  }
  return size;
}

double java_fileWrite(int file, zx_value data, int start, int count, double position) {
  if (file == 1 || file == 2) {
    /* In the order of what the program prints. */
    FILE *stream = file == 2 ? stderr : stdout;
    for (int i = 0; i < count; i++) {
      fputc((int)zxv_as_number(zxv_get(data, zxv_number(start + i))) & 255, stream);
    }
    return count;
  }
  if (start || count != (int)zxv_length(data)) {
    data = zxv_method2(data, "slice", zxv_number(start), zxv_number(start + count));
  }
  zx_value bytes = zxv_new_bytes(data);
  double done = 0;
  while (done < count) {
    double wrote = number_or_error(asked(
        zxv_record("file", text("fd:write"), "fd", zxv_number(file), "data", bytes,
                   "offset", zxv_number(done), "length", zxv_number(count - done),
                   "position", zxv_number(position < 0 ? -1 : position + done))));
    if (wrote < 0) {
      return wrote;
    }
    done += wrote;
  }
  return done;
}

/* close, fsync, tell or ftruncate to SIZE for an open file. */
double java_fileCall(zx_value call, int file, double size) {
  return number_or_error(
      asked(zxv_record("file", zxv_concat(text("fd:"), call), "fd", zxv_number(file),
                       "length", zxv_number(size))));
}

static zx_value status(zx_value info) {
  static const char *const names[] = {
      "mode",    "size", "mtimeSec", "mtimeNs", "atimeSec", "atimeNs", "ctimeSec",
      "ctimeNs", "dev",  "ino",      "uid",     "gid",      "nlink"};
  if (error_name[0]) {
    return zxv_null();
  }
  zx_value values = zxv_array();
  for (unsigned i = 0; i < sizeof names / sizeof *names; i++) {
    zxv_set(values, zxv_number(i), zxv_get(info, text(names[i])));
  }
  return values;
}

zx_value java_fileStatus(zx_value path, zx_value follow) {
  return status(asked(
      zxv_record("file", text(zxv_truth(follow) ? "stat" : "lstat"), "path", path)));
}

zx_value java_fileOpenStatus(int file) {
  return status(asked(zxv_record("file", text("fd:fstat"), "fd", zxv_number(file))));
}

/* The names in a folder in the order of the system. */
zx_value java_fileNames(zx_value path) {
  zx_value list = asked(zxv_record("file", text("readdir"), "path", path));
  return error_name[0] ? zxv_null() : zxv_get(list, text("names"));
}

/* unlink, rmdir, mkdir, chmod or access for a path, with a mode. */
double java_fileChange(zx_value call, zx_value path, int mode) {
  return number_or_error(
      asked(zxv_record("file", call, "path", path, "mode", zxv_number(mode))));
}

/* rename, link or symlink. */
double java_filePair(zx_value call, zx_value path, zx_value other) {
  return number_or_error(asked(zxv_record("file", call, "path", path, "to", other)));
}

/* realpath or readlink. */
zx_value java_fileResolve(zx_value call, zx_value path) {
  zx_value value = asked(zxv_record("file", call, "path", path));
  return error_name[0] ? zxv_null() : value;
}

/* Sets the time of a change, and of an access unless its part of a second is -1. */
double java_fileTimes(zx_value path, double changed, double changed_ns, double used,
                      double used_ns) {
  zx_value request =
      zxv_record("file", text("utimens"), "path", path, "mtime", zxv_number(changed),
                 "mtimeNs", zxv_number(changed_ns), "atime", zxv_number(used));
  zxv_set(request, text("atimeNs"), zxv_number(used_ns));
  return number_or_error(asked(request));
}

/* Gives a file to a user or a group, where -1 keeps the one it has. */
double java_fileOwner(zx_value path, int user, int group) {
  return number_or_error(asked(zxv_record("file", text("chown"), "path", path, "uid",
                                          zxv_number(user), "gid", zxv_number(group))));
}

/* All, free and usable bytes of the file system that holds a path, and those of a
 * block. */
zx_value java_fileSpace(zx_value path) {
  static const char *const names[] = {"blocks", "bfree", "bavail"};
  zx_value info = asked(zxv_record("file", text("statfs"), "path", path));
  if (error_name[0]) {
    return zxv_null();
  }
  double size = zxv_as_number(zxv_get(info, text("bsize")));
  zx_value values = zxv_array();
  for (int i = 0; i < 3; i++) {
    zxv_set(values, zxv_number(i),
            zxv_number(zxv_as_number(zxv_get(info, text(names[i]))) * size));
  }
  zxv_set(values, zxv_number(3), zxv_number(size));
  return values;
}
