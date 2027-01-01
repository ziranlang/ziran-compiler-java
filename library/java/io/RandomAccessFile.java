package java.io;

public class RandomAccessFile implements DataOutput, DataInput, Closeable {
  private final FileDescriptor file;
  private final DataInputStream in;
  private final DataOutputStream out;
  private final boolean sync;

  public RandomAccessFile(String path, String mode) throws FileNotFoundException {
    this(new File(path), mode);
  }

  public RandomAccessFile(File path, String mode) throws FileNotFoundException {
    if (!mode.equals("r") && !mode.startsWith("rw") || mode.length() > 2 && !mode.equals("rws") && !mode.equals("rwd"))
      throw new IllegalArgumentException("Illegal mode \"" + mode + "\" must be one of \"r\", \"rw\", \"rws\", or \"rwd\"");
    sync = mode.length() > 2;
    file = FileDescriptor.open(path.getPath(), mode.equals("r") ? "r" : "c");
    in = new DataInputStream(new FileInputStream(file));
    out = new DataOutputStream(new FileOutputStream(file));
  }

  public final FileDescriptor getFD() {
    return file;
  }

  public int read() throws IOException {
    return in.read();
  }

  public int read(byte[] target) throws IOException {
    return file.read(target, 0, target.length);
  }

  public int read(byte[] target, int start, int count) throws IOException {
    return file.read(target, start, count);
  }

  public final void readFully(byte[] target) throws IOException {
    in.readFully(target, 0, target.length);
  }

  public final void readFully(byte[] target, int start, int count) throws IOException {
    in.readFully(target, start, count);
  }

  public int skipBytes(int count) throws IOException {
    if (count <= 0) return 0;
    double place = file.tell(), left = file.length() - place;
    int skipped = (int) Math.max(0, Math.min(count, left));
    seek((long) (place + skipped));
    return skipped;
  }

  public void write(int value) throws IOException {
    out.write(value);
    stored();
  }

  public void write(byte[] data) throws IOException {
    write(data, 0, data.length);
  }

  public void write(byte[] data, int start, int count) throws IOException {
    file.write(data, start, count);
    stored();
  }

  private void stored() throws IOException {
    if (sync) file.sync();
  }

  public long getFilePointer() throws IOException {
    return (long) file.tell();
  }

  public void seek(long place) throws IOException {
    if (place < 0) throw new IOException("Negative seek offset");
    if (!file.valid()) throw new IOException("Stream Closed");
    file.position = place;
  }

  public long length() throws IOException {
    return (long) file.length();
  }

  public void setLength(long length) throws IOException {
    file.setLength(length);
  }

  public void close() throws IOException {
    file.close();
  }

  public final String readLine() throws IOException {
    StringBuilder line = new StringBuilder();
    int c = read();
    if (c < 0) return null;
    for (; c >= 0 && c != '\n'; c = read()) {
      if (c == '\r') {
        double place = file.tell();
        if (read() != '\n') file.position = place;
        break;
      }
      line.append((char) c);
    }
    return line.toString();
  }

  public final boolean readBoolean() throws IOException {
    return in.readBoolean();
  }

  public final byte readByte() throws IOException {
    return in.readByte();
  }

  public final int readUnsignedByte() throws IOException {
    return in.readUnsignedByte();
  }

  public final short readShort() throws IOException {
    return in.readShort();
  }

  public final int readUnsignedShort() throws IOException {
    return in.readUnsignedShort();
  }

  public final char readChar() throws IOException {
    return in.readChar();
  }

  public final int readInt() throws IOException {
    return in.readInt();
  }

  public final long readLong() throws IOException {
    return in.readLong();
  }

  public final float readFloat() throws IOException {
    return in.readFloat();
  }

  public final double readDouble() throws IOException {
    return in.readDouble();
  }

  public final String readUTF() throws IOException {
    return in.readUTF();
  }

  public final void writeBoolean(boolean value) throws IOException {
    out.writeBoolean(value);
    stored();
  }

  public final void writeByte(int value) throws IOException {
    out.writeByte(value);
    stored();
  }

  public final void writeShort(int value) throws IOException {
    out.writeShort(value);
    stored();
  }

  public final void writeChar(int value) throws IOException {
    out.writeChar(value);
    stored();
  }

  public final void writeInt(int value) throws IOException {
    out.writeInt(value);
    stored();
  }

  public final void writeLong(long value) throws IOException {
    out.writeLong(value);
    stored();
  }

  public final void writeFloat(float value) throws IOException {
    out.writeFloat(value);
    stored();
  }

  public final void writeDouble(double value) throws IOException {
    out.writeDouble(value);
    stored();
  }

  public final void writeBytes(String value) throws IOException {
    out.writeBytes(value);
    stored();
  }

  public final void writeChars(String value) throws IOException {
    out.writeChars(value);
    stored();
  }

  public final void writeUTF(String value) throws IOException {
    out.writeUTF(value);
    stored();
  }
}
