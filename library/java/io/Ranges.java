package java.io;

/** The checks of a part of an array or text, with the messages of the JDK. */
class Ranges {
  static void check(int start, int count, int size) {
    if ((start | count) < 0 || count > size - start)
      throw new IndexOutOfBoundsException("Range [" + start + ", " + start + " + " + count + ") out of bounds for length " + size);
  }

  static void text(int start, int end, int size) {
    if (start < 0 || start > end || end > size)
      throw new StringIndexOutOfBoundsException("begin " + start + ", end " + end + ", length " + size);
  }

  static void given(Object value) {
    if (value == null) throw new NullPointerException();
  }
}
