package java.io;

public class DataInputStream extends FilterInputStream implements DataInput {
  public DataInputStream(InputStream in) {
    super(in);
  }

  public final int read(byte[] target) throws IOException {
    return in.read(target, 0, target.length);
  }

  public final int read(byte[] target, int start, int count) throws IOException {
    return in.read(target, start, count);
  }

  public final void readFully(byte[] target) throws IOException {
    readFully(target, 0, target.length);
  }

  public final void readFully(byte[] target, int start, int count) throws IOException {
    Ranges.check(start, count, target.length);
    int done = 0;
    while (done < count) {
      int read = in.read(target, start + done, count - done);
      if (read < 0) throw new EOFException();
      done += read;
    }
  }

  public final int skipBytes(int count) throws IOException {
    int total = 0;
    while (total < count) {
      int skipped = (int) in.skip(count - total);
      if (skipped <= 0) break;
      total += skipped;
    }
    return total;
  }

  public final boolean readBoolean() throws IOException {
    return readUnsignedByte() != 0;
  }

  public final byte readByte() throws IOException {
    return (byte) readUnsignedByte();
  }

  public final int readUnsignedByte() throws IOException {
    int value = in.read();
    if (value < 0) throw new EOFException();
    return value;
  }

  public final short readShort() throws IOException {
    return (short) readUnsignedShort();
  }

  public final int readUnsignedShort() throws IOException {
    int high = readUnsignedByte();
    return high << 8 | readUnsignedByte();
  }

  public final char readChar() throws IOException {
    return (char) readUnsignedShort();
  }

  public final int readInt() throws IOException {
    int high = readUnsignedShort();
    return high << 16 | readUnsignedShort();
  }

  public final long readLong() throws IOException {
    long high = readInt();
    return (high << 32) + (readInt() & 0xFFFFFFFFL);
  }

  public final float readFloat() throws IOException {
    return Float.intBitsToFloat(readInt());
  }

  public final double readDouble() throws IOException {
    int high = readInt();
    return realOf(high, readInt());
  }

  private static native double realOf(int high, int low);

  @Deprecated
  public final String readLine() throws IOException {
    StringBuilder line = new StringBuilder();
    for (;;) {
      int c = in.read();
      if (c < 0) return line.length() == 0 ? null : line.toString();
      if (c == '\n') return line.toString();
      if (c == '\r') {
        int next = in.read();
        if (next != '\n' && next != -1) {
          if (!(in instanceof PushbackInputStream)) in = new PushbackInputStream(in);
          ((PushbackInputStream) in).unread(next);
        }
        return line.toString();
      }
      line.append((char) c);
    }
  }

  public final String readUTF() throws IOException {
    return ModifiedUtf.text(this);
  }

  public static final String readUTF(DataInput in) throws IOException {
    return ModifiedUtf.text(in);
  }
}
