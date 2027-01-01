package java.io;

/** The texts of readUTF and writeUTF: a length of two bytes, and a null of two bytes. */
public class ModifiedUtf {
  static byte[] bytes(String text) throws IOException {
    int size = 0;
    for (int i = 0; i < text.length(); i++) {
      int c = text.charAt(i);
      size += c >= 1 && c <= 127 ? 1 : c > 2047 ? 3 : 2;
    }
    if (size > 65535) {
      String head = text.substring(0, 8), tail = text.substring(text.length() - 8);
      throw new UTFDataFormatException("encoded string (" + head + "..." + tail + ") too long: " + size + " bytes");
    }
    byte[] data = new byte[size + 2];
    data[0] = (byte) (size >> 8);
    data[1] = (byte) size;
    int at = 2;
    for (int i = 0; i < text.length(); i++) {
      int c = text.charAt(i);
      if (c >= 1 && c <= 127) data[at++] = (byte) c;
      else {
        if (c > 2047) {
          data[at++] = (byte) (224 | c >> 12);
          data[at++] = (byte) (128 | c >> 6 & 63);
        } else data[at++] = (byte) (192 | c >> 6);
        data[at++] = (byte) (128 | c & 63);
      }
    }
    return data;
  }

  static String text(DataInput in) throws IOException {
    int size = in.readUnsignedShort();
    byte[] data = new byte[size];
    in.readFully(data, 0, size);
    return decode(data, 0);
  }

  /** The text of the bytes from AT. */
  public static String decode(byte[] data, int at) throws IOException {
    int size = data.length;
    StringBuilder text = new StringBuilder(size);
    while (at < size) {
      int c = data[at] & 255, kind = c >> 4;
      if (kind < 8) {
        at++;
        text.append((char) c);
      } else if (kind == 12 || kind == 13) {
        at += 2;
        if (at > size) throw new UTFDataFormatException("malformed input: partial character at end");
        int second = data[at - 1];
        if ((second & 192) != 128) throw new UTFDataFormatException("malformed input around byte " + at);
        text.append((char) ((c & 31) << 6 | second & 63));
      } else if (kind == 14) {
        at += 3;
        if (at > size) throw new UTFDataFormatException("malformed input: partial character at end");
        int second = data[at - 2], third = data[at - 1];
        if ((second & 192) != 128 || (third & 192) != 128)
          throw new UTFDataFormatException("malformed input around byte " + (at - 1));
        text.append((char) ((c & 15) << 12 | (second & 63) << 6 | third & 63));
      } else throw new UTFDataFormatException("malformed input around byte " + at);
    }
    return text.toString();
  }
}
