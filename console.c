#include <stdio.h>
#include <ziran_value.h>

/* Writes text in UTF-8 as it is, to standard output or standard error. */
void java_print(zx_value text, int error) {
  FILE *stream = error ? stderr : stdout;
  int length = zxv_length(text);
  for (int i = 0; i < length; i++) {
    unsigned code = (unsigned)zxv_char_code(text, i);
    if (code >= 0xd800 && code < 0xdc00 && i + 1 < length) {
      unsigned low = (unsigned)zxv_char_code(text, i + 1);
      if (low >= 0xdc00 && low < 0xe000) {
        code = 0x10000 + ((code - 0xd800) << 10) + (low - 0xdc00);
        i++;
      }
    }
    if (code >= 0xd800 && code < 0xe000) {
      code = '?';
    }
    if (code < 0x80) {
      fputc((int)code, stream);
      continue;
    }
    int more = code < 0x800 ? 1 : code < 0x10000 ? 2 : 3;
    static const unsigned char lead[] = {0, 0xc0, 0xe0, 0xf0};
    fputc((int)(lead[more] | code >> (6 * more)), stream);
    while (more--) {
      fputc((int)(0x80 | ((code >> (6 * more)) & 63)), stream);
    }
  }
}
