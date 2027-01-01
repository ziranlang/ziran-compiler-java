package java.util.zip;

/** A checksum that C computes. */
abstract class ByteSum implements Checksum {
  static final int CRC = 0, ADLER = 1, CASTAGNOLI = 2;
  private final int kind;
  private double sum;

  ByteSum(int kind) {
    this.kind = kind;
    reset();
  }

  private static native double zipSum(int kind, double before, byte[] data, int start, int count);

  public void update(int value) {
    sum = zipSum(kind, sum, new byte[] {(byte) value}, 0, 1);
  }

  public void update(byte[] data, int start, int count) {
    if (data == null) throw new NullPointerException();
    ZipStreams.range(data, start, count);
    sum = zipSum(kind, sum, data, start, count);
  }

  double value() {
    return sum;
  }

  public long getValue() {
    return (long) sum;
  }

  public void reset() {
    sum = kind == ADLER ? 1 : 0;
  }
}
