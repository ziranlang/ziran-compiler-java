package java.io;

public class DataOutputStream extends FilterOutputStream implements DataOutput {
  protected int written;

  public DataOutputStream(OutputStream out) {
    super(out);
  }

  private void more(int count) {
    int total = written + count;
    written = total < 0 ? Integer.MAX_VALUE : total;
  }

  public void write(int value) throws IOException {
    out.write(value);
    more(1);
  }

  public void write(byte[] data, int start, int count) throws IOException {
    out.write(data, start, count);
    more(count);
  }

  public void flush() throws IOException {
    out.flush();
  }

  public final void writeBoolean(boolean value) throws IOException {
    out.write(value ? 1 : 0);
    more(1);
  }

  public final void writeByte(int value) throws IOException {
    out.write(value);
    more(1);
  }

  private void send(int value, int size) throws IOException {
    byte[] data = new byte[size];
    for (int i = size - 1; i >= 0; i--) {
      data[i] = (byte) value;
      value >>= 8;
    }
    out.write(data, 0, size);
    more(size);
  }

  public final void writeShort(int value) throws IOException {
    send(value, 2);
  }

  public final void writeChar(int value) throws IOException {
    send(value, 2);
  }

  public final void writeInt(int value) throws IOException {
    send(value, 4);
  }

  public final void writeLong(long value) throws IOException {
    byte[] data = new byte[8];
    int high = (int) (value >> 32), low = (int) value;
    for (int i = 3; i >= 0; i--) {
      data[i] = (byte) high;
      data[i + 4] = (byte) low;
      high >>= 8;
      low >>= 8;
    }
    out.write(data, 0, 8);
    more(8);
  }

  public final void writeFloat(float value) throws IOException {
    writeInt(Float.floatToIntBits(value));
  }

  public final void writeDouble(double value) throws IOException {
    writeInt(realHigh(value));
    writeInt(realLow(value));
  }

  private static native int realHigh(double value);

  private static native int realLow(double value);

  public final void writeBytes(String text) throws IOException {
    for (int i = 0; i < text.length(); i++) out.write((byte) text.charAt(i));
    more(text.length());
  }

  public final void writeChars(String text) throws IOException {
    for (int i = 0; i < text.length(); i++) {
      int c = text.charAt(i);
      out.write(c >> 8 & 255);
      out.write(c & 255);
    }
    more(text.length() * 2);
  }

  public final void writeUTF(String text) throws IOException {
    byte[] data = ModifiedUtf.bytes(text);
    write(data, 0, data.length);
  }

  public final int size() {
    return written;
  }
}
