package java.nio;

/** The bytes of a file that stay in memory. Nothing else writes the file meanwhile. */
public class MappedByteBuffer extends ByteBuffer {
  MappedByteBuffer(byte[] items, int size) {
    super(items, 0, size);
    direct = true;
  }

  public final MappedByteBuffer load() {
    return this;
  }

  public final boolean isLoaded() {
    return true;
  }

  public MappedByteBuffer force() {
    return this;
  }
}
