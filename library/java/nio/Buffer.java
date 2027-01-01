package java.nio;

/** What all buffers have in common: the places, and whether a program may write. */
public abstract class Buffer {
  int marked = -1, at, end;
  final int size, offset;
  boolean locked, direct;

  Buffer(int offset, int size) {
    this.offset = offset;
    this.size = size;
    end = size;
  }

  static int room(int size) {
    if (size < 0) throw new IllegalArgumentException("capacity < 0: (" + size + " < 0)");
    return size;
  }

  void same(Buffer other) {
    at = other.at;
    end = other.end;
    marked = other.marked;
  }

  final int inside(int place) {
    return inside(place, end);
  }

  static int inside(int place, int size) {
    if (place < 0 || place >= size) throw new IndexOutOfBoundsException();
    return place;
  }

  static void range(int start, int count, int size) {
    if (start < 0 || count < 0 || start > size - count)
      throw new IndexOutOfBoundsException("Range [" + start + ", " + start + " + " + count + ") out of bounds for length " + size);
  }

  static void span(int from, int to, int size) {
    if (from < 0 || from > to || to > size)
      throw new IndexOutOfBoundsException("Range [" + from + ", " + to + ") out of bounds for length " + size);
  }

  final void writable() {
    if (locked) throw new ReadOnlyBufferException();
  }

  public final int capacity() {
    return size;
  }

  public final int position() {
    return at;
  }

  public Buffer position(int place) {
    if (place > end) throw new IllegalArgumentException("newPosition > limit: (" + place + " > " + end + ")");
    if (place < 0) throw new IllegalArgumentException("newPosition < 0: (" + place + " < 0)");
    if (marked > place) marked = -1;
    at = place;
    return this;
  }

  public final int limit() {
    return end;
  }

  public Buffer limit(int place) {
    if (place > size) throw new IllegalArgumentException("newLimit > capacity: (" + place + " > " + size + ")");
    if (place < 0) throw new IllegalArgumentException("newLimit < 0: (" + place + " < 0)");
    end = place;
    if (at > place) at = place;
    if (marked > place) marked = -1;
    return this;
  }

  public Buffer mark() {
    marked = at;
    return this;
  }

  public Buffer reset() {
    if (marked < 0) throw new InvalidMarkException();
    at = marked;
    return this;
  }

  public Buffer clear() {
    at = 0;
    end = size;
    marked = -1;
    return this;
  }

  public Buffer flip() {
    end = at;
    at = 0;
    marked = -1;
    return this;
  }

  public Buffer rewind() {
    at = 0;
    marked = -1;
    return this;
  }

  public final int remaining() {
    return Math.max(0, end - at);
  }

  public final boolean hasRemaining() {
    return at < end;
  }

  public boolean isReadOnly() {
    return locked;
  }

  public boolean isDirect() {
    return direct;
  }

  public abstract boolean hasArray();

  public abstract Object array();

  public abstract int arrayOffset();

  public abstract Buffer slice();

  public abstract Buffer slice(int from, int count);

  public abstract Buffer duplicate();
}
