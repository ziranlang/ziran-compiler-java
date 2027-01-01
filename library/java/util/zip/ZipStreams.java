package java.util.zip;

/** The streams of zlib.h. A handle stands for one of them. */
class ZipStreams {
  static final int OK = 0, END = 1, DICTIONARY = 2, NO_ROOM = -5;
  static final byte[] NONE = new byte[0];

  static native double zipOpen(int packs, int level, int strategy, int raw);

  static native int zipStep(double handle, byte[] in, int start, int size, byte[] out, int from, int room, int flush, int[] moved);

  static native String zipProblem(double handle);

  static native double zipAdler(double handle);

  static native int zipDictionary(double handle, byte[] data, int start, int size);

  static native void zipReset(double handle);

  static native void zipClose(double handle);

  static native byte[] zipPack(byte[] data, int size, int level, int raw);

  static void range(byte[] data, int start, int count) {
    if (start < 0 || count < 0 || start > data.length - count)
      throw new ArrayIndexOutOfBoundsException("Range [" + start + ", " + start + " + " + count + ") out of bounds for length " + data.length);
  }

  /** What is left of a buffer, which this reads. */
  static byte[] rest(java.nio.ByteBuffer buffer) {
    byte[] data = new byte[buffer.remaining()];
    buffer.get(data);
    return data;
  }
}
