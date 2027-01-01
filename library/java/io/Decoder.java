package java.io;

import java.nio.charset.MalformedInputException;

/** Turns the bytes of an array or stream into UTF-16 units. */
class Decoder {
  private final InputStream in;
  private final int set;
  private final boolean strict;
  private byte[] bytes;
  private int at, end, spare = -1;
  private boolean ended, little, begun;

  Decoder(InputStream in, int set, boolean strict) {
    this.in = in;
    this.set = set;
    this.strict = strict;
    bytes = new byte[8192];
    little = set == Encoding.UTF16LE;
  }

  Decoder(byte[] data, int start, int end, int set, boolean strict) {
    in = null;
    this.set = set;
    this.strict = strict;
    bytes = data;
    at = start;
    this.end = end;
    ended = true;
    little = set == Encoding.UTF16LE;
  }

  String historical() {
    return Encoding.historical(set);
  }

  String all() throws IOException {
    StringBuilder text = new StringBuilder(end - at);
    for (int c = next(); c >= 0; c = next()) text.append((char) c);
    return text.toString();
  }

  /** Reads until COUNT bytes are there, or the stream ends. */
  private boolean have(int count) throws IOException {
    while (end - at < count && !ended) {
      if (at > 0) {
        System.arraycopy(bytes, at, bytes, 0, end - at);
        end -= at;
        at = 0;
      }
      int read = in.read(bytes, end, bytes.length - end);
      if (read < 0) ended = true;
      else if (read == 0) throw new IOException("Underlying input stream returned zero bytes");
      else end += read;
    }
    return end - at >= count;
  }

  /** Whether a unit is there without waiting. */
  boolean ready() throws IOException {
    return spare >= 0 || at < end || (!ended && in.available() > 0);
  }

  private int malformed(int length) throws IOException {
    at += length;
    if (strict) throw new MalformedInputException(length);
    return 0xFFFD;
  }

  private int part(int index) {
    return at + index < end ? bytes[at + index] & 255 : -1;
  }

  private static boolean follows(int part) {
    return (part & 192) == 128 && part >= 0;
  }

  int next() throws IOException {
    if (spare >= 0) {
      int unit = spare;
      spare = -1;
      return unit;
    }
    if (at >= end && !have(1)) return -1;
    if (set >= Encoding.UTF16) return wide();
    int first = bytes[at] & 255;
    if (first < 128 || set == Encoding.LATIN1) {
      at++;
      return first;
    }
    return set == Encoding.ASCII ? malformed(1) : longer(first);
  }

  private int longer(int first) throws IOException {
    if (first < 0xC2 || first > 0xF4) return malformed(1);
    int size = first < 0xE0 ? 2 : first < 0xF0 ? 3 : 4;
    have(size);
    int second = part(1);
    if (second < 0) return malformed(1);
    if (!follows(second) || (first == 0xE0 && second < 0xA0) || (first == 0xF0 && second < 0x90) || (first == 0xF4 && second > 0x8F))
      return malformed(1);
    if (size == 2) {
      at += 2;
      return (first & 31) << 6 | second & 63;
    }
    int third = part(2);
    if (!follows(third)) return malformed(2);
    if (size == 3) {
      int unit = (first & 15) << 12 | (second & 63) << 6 | third & 63;
      if (unit >= 0xD800 && unit <= 0xDFFF) return malformed(3);
      at += 3;
      return unit;
    }
    int fourth = part(3);
    if (!follows(fourth)) return malformed(3);
    int point = ((first & 7) << 18 | (second & 63) << 12 | (third & 63) << 6 | fourth & 63) - 0x10000;
    at += 4;
    spare = 0xDC00 | point & 1023;
    return 0xD800 | point >> 10;
  }

  private int pair(int index) {
    return little ? part(index) | part(index + 1) << 8 : part(index) << 8 | part(index + 1);
  }

  private int wide() throws IOException {
    if (!have(2)) return malformed(1);
    if (!begun) {
      begun = true;
      if (set == Encoding.UTF16) {
        int mark = pair(0);
        if (mark == 0xFEFF || mark == 0xFFFE) {
          little = mark == 0xFFFE;
          at += 2;
          if (!have(1)) return -1;
          if (!have(2)) return malformed(1);
        }
      }
    }
    int unit = pair(0);
    if (unit < 0xD800 || unit > 0xDFFF) {
      at += 2;
      return unit;
    }
    if (unit >= 0xDC00 || !have(4)) return malformed(Math.min(unit >= 0xDC00 ? 2 : end - at, end - at));
    int low = pair(2);
    if (low < 0xDC00 || low > 0xDFFF) return malformed(4);
    at += 4;
    spare = low;
    return unit;
  }
}
