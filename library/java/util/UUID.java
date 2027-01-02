package java.util;

import java.security.MessageDigest;

/** A number of 128 bits in the text form 8-4-4-4-12, kept as four integers. */
public final class UUID implements Comparable<UUID> {
  private final int a;
  private final int b;
  private final int c;
  private final int d;

  private UUID(int a, int b, int c, int d) {
    this.a = a;
    this.b = b;
    this.c = c;
    this.d = d;
  }

  public UUID(long most, long least) {
    this((int) (most >>> 32), (int) most, (int) (least >>> 32), (int) least);
  }

  /** The number that NAME always gives. */
  public static UUID nameUUIDFromBytes(byte[] name) {
    byte[] sum = MessageDigest.$sum("MD5", name);
    return new UUID(
        whole(sum, 0), (whole(sum, 4) & 0xffff0fff) | 0x3000, (whole(sum, 8) & 0x3fffffff) | 0x80000000, whole(sum, 12));
  }

  private static int whole(byte[] bytes, int at) {
    return bytes[at] << 24 | (bytes[at + 1] & 255) << 16 | (bytes[at + 2] & 255) << 8 | bytes[at + 3] & 255;
  }

  public long getMostSignificantBits() {
    return (long) a << 32 | b & 0xffffffffL;
  }

  public long getLeastSignificantBits() {
    return (long) c << 32 | d & 0xffffffffL;
  }

  private void needTime() {
    if (version() != 1) throw new UnsupportedOperationException("Not a time-based UUID");
  }

  public long timestamp() {
    needTime();
    return (b & 0xfffL) << 48 | (b >>> 16 & 0xffffL) << 32 | a & 0xffffffffL;
  }

  public int clockSequence() {
    needTime();
    return c >>> 16 & 0x3fff;
  }

  public long node() {
    needTime();
    return (c & 0xffffL) << 32 | d & 0xffffffffL;
  }

  private static int bits() {
    return (int) (Math.random() * 4294967296.0 - 2147483648.0);
  }

  public static UUID randomUUID() {
    return new UUID(bits(), (bits() & 0xffff0fff) | 0x4000, (bits() & 0x3fffffff) | 0x80000000, bits());
  }

  /** The last 32 bits of the digits from FROM to TO. */
  private static int part(String text, int from, int to) {
    if (from >= to) throw new NumberFormatException("");
    int value = 0;
    for (int i = from; i < to; i++) {
      int digit = Character.digit(text.charAt(i), 16);
      if (digit < 0) {
        throw new NumberFormatException("Error at index " + (i - from) + " in: \"" + text.substring(from, to) + "\"");
      }
      value = (value << 4) | digit;
    }
    return value;
  }

  public static UUID fromString(String name) {
    if (name.length() > 36) throw new IllegalArgumentException("UUID string too large");
    int one = name.indexOf('-');
    int two = name.indexOf('-', one + 1);
    int three = name.indexOf('-', two + 1);
    int four = name.indexOf('-', three + 1);
    if (one < 0 || two < 0 || three < 0 || four < 0 || name.indexOf('-', four + 1) >= 0) {
      throw new IllegalArgumentException("Invalid UUID string: " + name);
    }
    int end = name.length();
    int first = part(name, 0, one);
    int second = (part(name, one + 1, two) << 16) | (part(name, two + 1, three) & 0xffff);
    int third = part(name, three + 1, four) << 16;
    int last = part(name, four + 1, end);
    if (end - four > 9) third |= part(name, four + 1, end - 8) & 0xffff;
    return new UUID(first, second, third, last);
  }

  public int version() {
    return (b >> 12) & 15;
  }

  public int variant() {
    return c >= 0 ? 0 : (c & 0x40000000) == 0 ? 2 : c >>> 29;
  }

  private static void digits(StringBuilder out, int value, int count) {
    for (int i = count - 1; i >= 0; i--) out.append("0123456789abcdef".charAt((value >>> (i * 4)) & 15));
  }

  public String toString() {
    StringBuilder out = new StringBuilder();
    digits(out, a, 8);
    out.append('-');
    digits(out, b >>> 16, 4);
    out.append('-');
    digits(out, b, 4);
    out.append('-');
    digits(out, c >>> 16, 4);
    out.append('-');
    digits(out, c, 4);
    digits(out, d, 8);
    return out.toString();
  }

  public int hashCode() {
    return a ^ b ^ c ^ d;
  }

  public boolean equals(Object other) {
    if (!(other instanceof UUID)) return false;
    UUID id = (UUID) other;
    return a == id.a && b == id.b && c == id.c && d == id.d;
  }

  public int compareTo(UUID other) {
    if (a != other.a) return a < other.a ? -1 : 1;
    if (b != other.b) return Integer.compareUnsigned(b, other.b) < 0 ? -1 : 1;
    if (c != other.c) return c < other.c ? -1 : 1;
    return Integer.compareUnsigned(d, other.d);
  }
}
