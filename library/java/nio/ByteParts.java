package java.nio;

import java.nio.ByteOrder;

/** Longs and doubles as two halves. */
class ByteParts {
  static long join(int high, int low) {
    return ((long) high << 32) + (low & 0xffffffffL);
  }

  static int low(long value) {
    return (int) value;
  }

  static int high(long value) {
    return (int) (value >> 32);
  }

  private static native double realOf(int high, int low);

  private static native int realHigh(double value);

  private static native int realLow(double value);

  static double real(ByteBuffer bytes, int place) {
    boolean big = bytes.order() == ByteOrder.BIG_ENDIAN;
    return realOf(bytes.four(place + (big ? 0 : 4)), bytes.four(place + (big ? 4 : 0)));
  }

  static void real(ByteBuffer bytes, int place, double value) {
    boolean big = bytes.order() == ByteOrder.BIG_ENDIAN;
    bytes.four(place + (big ? 0 : 4), realHigh(value));
    bytes.four(place + (big ? 4 : 0), realLow(value));
  }
}
