package java.io;

import java.nio.charset.MalformedInputException;
import java.nio.charset.UnmappableCharacterException;

/** Turns UTF-16 units into bytes, which wait in an array. */
class Encoder {
  private final int set;
  private final boolean strict;
  private int high = -1;
  private boolean begun;
  byte[] bytes = new byte[512];
  int count;

  Encoder(int set, boolean strict) {
    this.set = set;
    this.strict = strict;
  }

  String historical() {
    return Encoding.historical(set);
  }

  private void add(int value) {
    if (count == bytes.length) {
      byte[] more = new byte[count * 2];
      System.arraycopy(bytes, 0, more, 0, count);
      bytes = more;
    }
    bytes[count++] = (byte) value;
  }

  private void wide(int unit) {
    if (!begun) {
      begun = true;
      if (set == Encoding.UTF16) wide(0xFEFF);
    }
    add(set == Encoding.UTF16LE ? unit : unit >> 8);
    add(set == Encoding.UTF16LE ? unit >> 8 : unit);
  }

  private void unknown(boolean malformed) throws IOException {
    if (strict) {
      if (malformed) throw new MalformedInputException(1);
      throw new UnmappableCharacterException(1);
    }
    if (set >= Encoding.UTF16) wide(0xFFFD);
    else add('?');
  }

  void put(int unit) throws IOException {
    if (high >= 0) {
      int first = high;
      high = -1;
      if (unit >= 0xDC00 && unit <= 0xDFFF) {
        if (set >= Encoding.UTF16) {
          wide(first);
          wide(unit);
        } else if (set == Encoding.UTF8) {
          int point = 0x10000 + ((first & 1023) << 10 | unit & 1023);
          add(240 | point >> 18);
          add(128 | point >> 12 & 63);
          add(128 | point >> 6 & 63);
          add(128 | point & 63);
        } else unknown(false);
        return;
      }
      unknown(true);
    }
    if (unit < 128 && set < Encoding.UTF16) add(unit);
    else if (unit >= 0xD800 && unit <= 0xDBFF) high = unit;
    else if (unit >= 0xDC00 && unit <= 0xDFFF) unknown(true);
    else if (set >= Encoding.UTF16) wide(unit);
    else if (set == Encoding.LATIN1 && unit < 256) add(unit);
    else if (set != Encoding.UTF8) unknown(false);
    else if (unit < 2048) {
      add(192 | unit >> 6);
      add(128 | unit & 63);
    } else {
      add(224 | unit >> 12);
      add(128 | unit >> 6 & 63);
      add(128 | unit & 63);
    }
  }

  /** The end of the text: half a character is none. */
  void finish() throws IOException {
    if (high >= 0) {
      high = -1;
      unknown(true);
    }
  }

  byte[] taken() {
    byte[] data = new byte[count];
    System.arraycopy(bytes, 0, data, 0, count);
    count = 0;
    return data;
  }
}
