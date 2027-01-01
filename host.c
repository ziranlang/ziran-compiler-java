#define _POSIX_C_SOURCE 200809L
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include <sys/utsname.h>
#include <time.h>
#include <ziran_value.h>

/* The native methods of library/java/lang: rests, stacks that go on later, the
 * environment, the local time, the arguments and the end of the program. */

/* A double from the two halves of its bits, and the halves of a double. */
double java_realOf(int high, int low) {
  uint64_t bits = (uint64_t)(uint32_t)high << 32 | (uint32_t)low;
  double value;
  memcpy(&value, &bits, sizeof value);
  return value;
}

static uint64_t real_bits(double value) {
  uint64_t bits;
  memcpy(&bits, &value, sizeof bits);
  return bits;
}

int java_realHigh(double value) {
  return (int)(real_bits(value) >> 32);
}

int java_realLow(double value) {
  return (int)(uint32_t)real_bits(value);
}

/* Rests the program for MILLISECONDS. */
void java_pause(double milliseconds) {
  if (milliseconds > 0) {
    double seconds = milliseconds / 1000, whole = (double)(time_t)seconds;
    struct timespec pause = {(time_t)whole, (long)((seconds - whole) * 1e9)};
    nanosleep(&pause, NULL);
  }
}

static zx_value java_work(zx_value work, zx_value arguments) {
  (void)arguments;
  return zxv_method0(work, "go");
}

zx_value java_stack(zx_value work) {
  return zxv_fiber_new(zxv_bind(java_work, work));
}

void java_resume(zx_value stack) {
  zx_value answer = zxv_fiber_resume(stack, zxv_undefined());
  if ((int)zxv_as_number(zxv_get(answer, zxv_number(0))) == 2) {
    zxv_throw(zxv_get(answer, zxv_number(1)));
  }
}

void java_leave(void) {
  zxv_fiber_yield(zxv_undefined());
}

/* The words after the name of the program, or none where a host has no command line.
 * The bare runner is one more word before that name. */
zx_value java_arguments(void) {
  zx_value words = zxv_call1(zxv_value_service("process"), zxv_null());
  if (!zxv_is_array(words) || !zxv_length(words)) {
    return zxv_array();
  }
  zx_value first = zxv_get(words, zxv_number(0));
  int bare = zxv_truth(zxv_method1(first, "endsWith", zxv_string("ziran-run")));
  return zxv_method1(words, "slice", zxv_number(1 + bare));
}

/* What an error keeps beside its message, or null. */
zx_value java_errorPart(zx_value error, zx_value name) {
  zx_value part = zxv_get(error, name);
  return zxv_equal(part, zxv_undefined()) ? zxv_null() : part;
}

void java_errorKeep(zx_value error, zx_value name, zx_value value) {
  zxv_set(error, name, value);
}

double java_heap(void) {
  return zxv_as_number(zxv_call0(zxv_native("process.heapBytes")));
}

void java_exit(int status) {
  exit(status);
}

static zx_value java_text(const char *text) {
  return text ? zxv_string(text) : zxv_null();
}

zx_value java_variable(zx_value key) {
  char *name = zxv_utf8(key);
  zx_value text = java_text(getenv(name));
  free(name);
  return text;
}

/* A property that depends on the system. */
zx_value java_property(zx_value key) {
  struct utsname system;
  if (uname(&system) < 0) {
    return zxv_null();
  }
  int mac = !strcmp(system.sysname, "Darwin");
  if (zxv_equal(key, zxv_string("java.io.tmpdir"))) {
    const char *own = mac ? getenv("TMPDIR") : NULL;
    return java_text(own ? own : "/tmp");
  }
  if (zxv_equal(key, zxv_string("os.name"))) {
    return java_text(mac ? "Mac OS X" : system.sysname);
  }
  if (zxv_equal(key, zxv_string("os.version"))) {
    return java_text(system.release);
  }
  return java_text(!mac && !strcmp(system.machine, "x86_64") ? "amd64"
                                                             : system.machine);
}

static const struct tm *java_local(double milliseconds) {
  time_t seconds = (time_t)(milliseconds >= 0 ? milliseconds / 1000
                                              : -((999 - milliseconds) / 1000));
  return localtime(&seconds);
}

/* The seconds that the local time is ahead of UTC at a time. */
double java_offset(double milliseconds) {
  const struct tm *local = java_local(milliseconds);
  return local ? (double)local->tm_gmtoff : 0;
}

/* The short name of the local time zone at a time. */
zx_value java_zone(double milliseconds) {
  const struct tm *local = java_local(milliseconds);
  return java_text(local ? local->tm_zone : "UTC");
}
