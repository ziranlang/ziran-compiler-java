/* The native methods of library/java/util/zip: checksums and the streams of zlib.h. */
#define _GNU_SOURCE
#include <math.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>
#include <ziran_value.h>
#include <zlib.h>

/* The bytes from START of a Java array, for the caller to free. */
static Bytef *octets(zx_value data, int start, int size) {
  Bytef *bytes = malloc(size ? size : 1);
  if (!bytes) {
    zxv_throw(zxv_error(zxv_string("OutOfMemoryError")));
  }
  for (int i = 0; i < size; i++) {
    bytes[i] = (Bytef)(int)zxv_as_number(zxv_get(data, zxv_number(start + i)));
  }
  return bytes;
}

static void give(zx_value target, int start, const Bytef *bytes, int size) {
  for (int i = 0; i < size; i++) {
    zxv_set(target, zxv_number(start + i), zxv_number((int8_t)bytes[i]));
  }
}

enum { CRC, ADLER, CASTAGNOLI };

/* The checksum of the bytes before and of SIZE bytes more. */
double java_zipSum(int kind, double before, zx_value data, int start, int size) {
  Bytef *bytes = octets(data, start, size);
  uint32_t sum = (uint32_t)before;
  if (kind == CRC) {
    sum = (uint32_t)crc32(sum, bytes, size);
  } else if (kind == ADLER) {
    sum = (uint32_t)adler32(sum, bytes, size);
  } else {
    sum = ~sum;
    for (int i = 0; i < size; i++) {
      sum ^= bytes[i];
      for (int bit = 0; bit < 8; bit++) {
        sum = sum >> 1 ^ (sum & 1 ? 0x82f63b78u : 0);
      }
    }
    sum = ~sum;
  }
  free(bytes);
  return sum;
}

typedef struct {
  z_stream stream;
  int packs;
} ZipStream;

static ZipStream *zip_stream(double handle) {
  return (ZipStream *)(uintptr_t)handle;
}

/* Starts a stream that packs or unpacks. RAW leaves out the header of zlib. */
double java_zipOpen(int packs, int level, int strategy, int raw) {
  ZipStream *zip = calloc(1, sizeof *zip);
  if (!zip) {
    return 0;
  }
  zip->packs = packs;
  int bits = raw ? -MAX_WBITS : MAX_WBITS;
  int status = packs ? deflateInit2(&zip->stream, level, Z_DEFLATED, bits, 8, strategy)
                     : inflateInit2(&zip->stream, bits);
  if (status != Z_OK) {
    free(zip);
    return 0;
  }
  return (double)(uintptr_t)zip;
}

/* Goes on with a part of IN and room in OUT. MOVED gets how much of both it used. */
int java_zipStep(double handle, zx_value in, int start, int size, zx_value out,
                 int from, int room, int flush, zx_value moved) {
  ZipStream *zip = zip_stream(handle);
  Bytef *bytes = octets(in, start, size), *space = malloc(room ? room : 1);
  if (!space) {
    free(bytes);
    zxv_throw(zxv_error(zxv_string("OutOfMemoryError")));
  }
  zip->stream.next_in = bytes;
  zip->stream.avail_in = size;
  zip->stream.next_out = space;
  zip->stream.avail_out = room;
  int status = zip->packs ? deflate(&zip->stream, flush) : inflate(&zip->stream, flush);
  int made = room - (int)zip->stream.avail_out;
  give(out, from, space, made);
  zxv_set(moved, zxv_number(0), zxv_number(size - (int)zip->stream.avail_in));
  zxv_set(moved, zxv_number(1), zxv_number(made));
  free(bytes);
  free(space);
  return status;
}

zx_value java_zipProblem(double handle) {
  const char *message = zip_stream(handle)->stream.msg;
  return message ? zxv_string(message) : zxv_null();
}

double java_zipAdler(double handle) {
  return zip_stream(handle)->stream.adler;
}

int java_zipDictionary(double handle, zx_value data, int start, int size) {
  ZipStream *zip = zip_stream(handle);
  Bytef *bytes = octets(data, start, size);
  int status = zip->packs ? deflateSetDictionary(&zip->stream, bytes, size)
                          : inflateSetDictionary(&zip->stream, bytes, size);
  free(bytes);
  return status;
}

void java_zipReset(double handle) {
  ZipStream *zip = zip_stream(handle);
  if (zip->packs) {
    deflateReset(&zip->stream);
  } else {
    inflateReset(&zip->stream);
  }
}

void java_zipClose(double handle) {
  ZipStream *zip = zip_stream(handle);
  if (zip->packs) {
    deflateEnd(&zip->stream);
  } else {
    inflateEnd(&zip->stream);
  }
  free(zip);
}

/* A whole text at once, which packs better than a stream. */
zx_value java_zipPack(zx_value data, int size, int level, int raw) {
  Bytef *bytes = octets(data, 0, size);
  size_t count = 0;
  Bytef *packed = zc_compress(raw ? ZC_DEFLATE : ZC_ZLIB, bytes, size,
                              level < 0 ? 6 : level, &count);
  free(bytes);
  if (!packed) {
    zxv_throw(zxv_error(zxv_string("OutOfMemoryError")));
  }
  zx_value result = zxv_array();
  give(result, 0, packed, (int)count);
  free(packed);
  return result;
}

/* The time in milliseconds as the date and time of DOS in the time zone here, or 0 for
 * a year before 1980. */
double java_zipDosTime(double time) {
  time_t seconds = (time_t)floor(time / 1000);
  struct tm local;
  if (!localtime_r(&seconds, &local) || local.tm_year < 80) {
    return 0;
  }
  return (double)((uint32_t)(local.tm_year - 80) << 25 |
                  (uint32_t)(local.tm_mon + 1) << 21 | (uint32_t)local.tm_mday << 16 |
                  (uint32_t)local.tm_hour << 11 | (uint32_t)local.tm_min << 5 |
                  (uint32_t)local.tm_sec >> 1);
}

double java_zipJavaTime(double dos) {
  uint32_t date = (uint32_t)dos;
  struct tm local = {.tm_year = (int)(date >> 25 & 127) + 80,
                     .tm_mon = (int)(date >> 21 & 15) - 1,
                     .tm_mday = (int)(date >> 16 & 31),
                     .tm_hour = (int)(date >> 11 & 31),
                     .tm_min = (int)(date >> 5 & 63),
                     .tm_sec = (int)(date << 1 & 62),
                     .tm_isdst = -1};
  return (double)mktime(&local) * 1000;
}

/* The seconds from UTC to the local time here at a time in seconds. */
double java_zipOffset(double time) {
  time_t seconds = (time_t)time;
  struct tm local;
  return localtime_r(&seconds, &local) ? (double)local.tm_gmtoff : 0;
}

/* The time in seconds at which a clock here shows what one of UTC shows at CLOCK. */
double java_zipInstant(double clock) {
  time_t seconds = (time_t)clock;
  struct tm local;
  if (!gmtime_r(&seconds, &local)) {
    return clock;
  }
  local.tm_isdst = -1;
  return (double)mktime(&local);
}
