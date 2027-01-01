package java.util.zip;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/** Numbers and texts in the headers of a ZIP file. */
class ZipBytes {
  static int two(byte[] data, int at) {
    return data[at] & 255 | (data[at + 1] & 255) << 8;
  }

  static long four(byte[] data, int at) {
    return two(data, at) + two(data, at + 2) * 65536L;
  }

  static void put(ByteArrayOutputStream out, long value, int size) {
    for (; size > 0; size--) {
      out.write((int) (value % 256));
      value /= 256;
    }
  }

  static boolean utf(Charset charset) {
    return charset.name().equals("UTF-8");
  }

  static byte[] bytes(String text, Charset charset) {
    byte[] data = text.getBytes(charset);
    if (!utf(charset) && !new String(data, charset).equals(text)) throw new IllegalArgumentException("UNMAPPABLE[1]");
    return data;
  }

  static String text(byte[] data, int start, int count, Charset charset) {
    return new String(data, start, count, charset);
  }

  static String wrong(String what, long expected, long got) {
    return "invalid entry " + what + " (expected " + expected + " but got " + got + " bytes)";
  }

  static String wrongSum(String what, long expected, long got) {
    return "invalid entry " + what + " (expected 0x" + Long.toHexString(expected) + " but got 0x" + Long.toHexString(got) + ")";
  }
}
