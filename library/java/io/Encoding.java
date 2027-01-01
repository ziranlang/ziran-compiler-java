package java.io;

import java.nio.charset.Charset;

/** The character sets that every JDK has, by number. */
public class Encoding {
  public static final int UTF8 = 0, LATIN1 = 1, ASCII = 2, UTF16 = 3, UTF16BE = 4, UTF16LE = 5;
  private static final String[] HISTORICAL = {"UTF8", "ISO8859_1", "ASCII", "UTF-16", "UnicodeBigUnmarked", "UnicodeLittleUnmarked"};

  private static int find(String name) {
    String key = name.toUpperCase().replace("-", "").replace("_", "").replace(":", "");
    switch (key) {
      case "UTF8":
        return UTF8;
      case "ISO88591":
      case "LATIN1":
      case "88591":
      case "L1":
      case "CP819":
      case "IBM819":
        return LATIN1;
      case "USASCII":
      case "ASCII":
      case "ISO646US":
      case "646":
        return ASCII;
      case "UTF16":
      case "UNICODE":
        return UTF16;
      case "UTF16BE":
      case "UNICODEBIGUNMARKED":
      case "XUTF16BE":
        return UTF16BE;
      case "UTF16LE":
      case "UNICODELITTLEUNMARKED":
      case "XUTF16LE":
        return UTF16LE;
      default:
        return -1;
    }
  }

  static int named(String name) throws UnsupportedEncodingException {
    if (name == null) throw new NullPointerException("charsetName");
    int set = find(name);
    if (set < 0) throw new UnsupportedEncodingException(name);
    return set;
  }

  public static int of(Charset charset) {
    if (charset == null) throw new NullPointerException("charset");
    int set = find(charset.name());
    if (set < 0) throw new UnsupportedOperationException(charset.name());
    return set;
  }

  static String historical(int set) {
    return HISTORICAL[set];
  }

  /** The text of bytes, with U+FFFD in place of what is no character. */
  public static String text(byte[] data, int start, int end, int set) {
    try {
      return new Decoder(data, start, end, set, false).all();
    } catch (IOException never) {
      throw new UncheckedIOException(never);
    }
  }

  /** The text of bytes, or an exception where they are no text. */
  public static String strictText(byte[] data, int set) throws IOException {
    return new Decoder(data, 0, data.length, set, true).all();
  }

  /** The bytes of a text. */
  public static byte[] bytes(String text, int set, boolean strict) throws IOException {
    Encoder encoder = new Encoder(set, strict);
    for (int i = 0; i < text.length(); i++) encoder.put(text.charAt(i));
    encoder.finish();
    return encoder.taken();
  }
}
