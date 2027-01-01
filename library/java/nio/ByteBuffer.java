package java.nio;

import java.nio.ByteOrder;

public class ByteBuffer extends Buffer implements Comparable<ByteBuffer> {
  private final byte[] items;
  private ByteOrder order = ByteOrder.BIG_ENDIAN;

  ByteBuffer(byte[] items, int offset, int size) {
    super(offset, size);
    this.items = items;
  }

  public static ByteBuffer allocate(int size) {
    return new ByteBuffer(new byte[room(size)], 0, size);
  }

  public static ByteBuffer wrap(byte[] data, int start, int count) {
    if (start < 0 || count < 0 || start > data.length - count) throw new IndexOutOfBoundsException();
    ByteBuffer buffer = new ByteBuffer(data, 0, data.length);
    buffer.end = start + count;
    buffer.at = start;
    return buffer;
  }

  public static ByteBuffer wrap(byte[] data) {
    return wrap(data, 0, data.length);
  }

  public static ByteBuffer allocateDirect(int size) {
    ByteBuffer buffer = allocate(size);
    buffer.direct = true;
    return buffer;
  }

  ByteBuffer part(int from, int count) {
    ByteBuffer part = new ByteBuffer(items, offset + from, count);
    part.locked = locked;
    part.direct = direct;
    return part;
  }

  public ByteBuffer slice() {
    return part(at, end - at);
  }

  public ByteBuffer slice(int from, int count) {
    range(from, count, end);
    return part(from, count);
  }

  public ByteBuffer duplicate() {
    ByteBuffer copy = part(0, size);
    copy.same(this);
    return copy;
  }

  public ByteBuffer asReadOnlyBuffer() {
    ByteBuffer copy = duplicate();
    copy.locked = true;
    return copy;
  }

  byte load(int place) {
    return items[offset + place];
  }

  void store(int place, byte value) {
    items[offset + place] = value;
  }

  /** The place of COUNT bytes that the next relative call takes. */
  private int next(int count) {
    int place = at;
    if (end - place < count) throw new BufferUnderflowException();
    at += count;
    return place;
  }

  private int room(int count, int place) {
    writable();
    if (place < 0) {
      place = at;
      if (end - place < count) throw new BufferOverflowException();
      at += count;
    }
    return place;
  }

  private int whole(int place, int count) {
    if (place < 0 || place > end - count) throw new IndexOutOfBoundsException();
    return place;
  }

  int two(int place) {
    int one = items[offset + place], other = items[offset + place + 1];
    return order == ByteOrder.BIG_ENDIAN ? one << 8 | other & 255 : other << 8 | one & 255;
  }

  void two(int place, int value) {
    boolean big = order == ByteOrder.BIG_ENDIAN;
    items[offset + place + (big ? 1 : 0)] = (byte) value;
    items[offset + place + (big ? 0 : 1)] = (byte) (value >> 8);
  }

  int four(int place) {
    int one = two(place), other = two(place + 2);
    return order == ByteOrder.BIG_ENDIAN ? one << 16 | other & 65535 : other << 16 | one & 65535;
  }

  void four(int place, int value) {
    boolean big = order == ByteOrder.BIG_ENDIAN;
    two(place + (big ? 2 : 0), value);
    two(place + (big ? 0 : 2), value >> 16);
  }

  long eight(int place) {
    boolean big = order == ByteOrder.BIG_ENDIAN;
    return ByteParts.join(four(place + (big ? 0 : 4)), four(place + (big ? 4 : 0)));
  }

  void eight(int place, long value) {
    boolean big = order == ByteOrder.BIG_ENDIAN;
    four(place + (big ? 4 : 0), ByteParts.low(value));
    four(place + (big ? 0 : 4), ByteParts.high(value));
  }

  public byte get() {
    if (at >= end) throw new BufferUnderflowException();
    return load(at++);
  }

  public byte get(int place) {
    return load(inside(place));
  }

  public ByteBuffer get(byte[] target, int start, int count) {
    range(start, count, target.length);
    if (count > end - at) throw new BufferUnderflowException();
    for (int i = 0; i < count; i++) target[start + i] = load(at + i);
    at += count;
    return this;
  }

  public ByteBuffer get(byte[] target) {
    return get(target, 0, target.length);
  }

  public ByteBuffer get(int place, byte[] target, int start, int count) {
    range(place, count, end);
    range(start, count, target.length);
    for (int i = 0; i < count; i++) target[start + i] = load(place + i);
    return this;
  }

  public ByteBuffer get(int place, byte[] target) {
    return get(place, target, 0, target.length);
  }

  public ByteBuffer put(byte value) {
    writable();
    if (at >= end) throw new BufferOverflowException();
    store(at++, value);
    return this;
  }

  public ByteBuffer put(int place, byte value) {
    writable();
    store(inside(place), value);
    return this;
  }

  public ByteBuffer put(byte[] source, int start, int count) {
    writable();
    range(start, count, source.length);
    if (count > end - at) throw new BufferOverflowException();
    for (int i = 0; i < count; i++) store(at + i, source[start + i]);
    at += count;
    return this;
  }

  public ByteBuffer put(byte[] source) {
    return put(source, 0, source.length);
  }

  public ByteBuffer put(int place, byte[] source, int start, int count) {
    range(place, count, end);
    range(start, count, source.length);
    writable();
    for (int i = 0; i < count; i++) store(place + i, source[start + i]);
    return this;
  }

  public ByteBuffer put(int place, byte[] source) {
    return put(place, source, 0, source.length);
  }

  /** Copies also when both share their items. */
  private void copy(int place, ByteBuffer source, int from, int count) {
    byte[] held = new byte[count];
    for (int i = 0; i < count; i++) held[i] = source.load(from + i);
    for (int i = 0; i < count; i++) store(place + i, held[i]);
  }

  public ByteBuffer put(ByteBuffer source) {
    if (source == this) throw new IllegalArgumentException("The source buffer is this buffer");
    writable();
    int count = source.end - source.at;
    if (count > end - at) throw new BufferOverflowException();
    copy(at, source, source.at, count);
    at += count;
    source.at += count;
    return this;
  }

  public ByteBuffer put(int place, ByteBuffer source, int from, int count) {
    range(place, count, end);
    range(from, count, source.end);
    writable();
    copy(place, source, from, count);
    return this;
  }

  public ByteBuffer compact() {
    writable();
    int count = end - at;
    for (int i = 0; i < count; i++) store(i, load(at + i));
    at = count;
    end = size;
    marked = -1;
    return this;
  }

  public ByteBuffer position(int place) {
    super.position(place);
    return this;
  }

  public ByteBuffer limit(int place) {
    super.limit(place);
    return this;
  }

  public ByteBuffer mark() {
    super.mark();
    return this;
  }

  public ByteBuffer reset() {
    super.reset();
    return this;
  }

  public ByteBuffer clear() {
    super.clear();
    return this;
  }

  public ByteBuffer flip() {
    super.flip();
    return this;
  }

  public ByteBuffer rewind() {
    super.rewind();
    return this;
  }

  public final boolean hasArray() {
    return items != null && !direct && !locked;
  }

  public final byte[] array() {
    if (items == null || direct) throw new UnsupportedOperationException();
    writable();
    return items;
  }

  public final int arrayOffset() {
    if (items == null || direct) throw new UnsupportedOperationException();
    writable();
    return offset;
  }

  public final ByteOrder order() {
    return order;
  }

  public final ByteBuffer order(ByteOrder order) {
    this.order = order == ByteOrder.BIG_ENDIAN ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN;
    return this;
  }

  /** The rest of the bytes in the order of now, for a view of another kind. */
  private ByteBuffer bytes() {
    ByteBuffer rest = part(at, end - at);
    rest.order = order;
    return rest;
  }

  public final int alignmentOffset(int place, int unit) {
    if (place < 0) throw new IllegalArgumentException("Index less than zero: " + place);
    if (unit < 1 || (unit & unit - 1) != 0) throw new IllegalArgumentException("Unit size not a power of two: " + unit);
    if (unit > 8 && !direct) throw new UnsupportedOperationException("Unit size unsupported for non-direct buffers: " + unit);
    return offset + place & unit - 1;
  }

  public final ByteBuffer alignedSlice(int unit) {
    int first = alignmentOffset(at, unit), last = alignmentOffset(end, unit);
    int from = at + (first > 0 ? unit - first : 0), to = end - last;
    if (from > end || to < at) from = to = at;
    return slice(from, to - from);
  }

  public char getChar() {
    return (char) two(next(2));
  }

  public char getChar(int place) {
    return (char) two(whole(place, 2));
  }

  public ByteBuffer putChar(char value) {
    two(room(2, -1), value);
    return this;
  }

  public ByteBuffer putChar(int place, char value) {
    writable();
    two(whole(place, 2), value);
    return this;
  }

  public CharBuffer asCharBuffer() {
    CharBuffer view = new CharBuffer(null, bytes(), 0, (end - at) / 2);
    view.locked = locked;
    view.direct = direct;
    return view;
  }

  public short getShort() {
    return (short) two(next(2));
  }

  public short getShort(int place) {
    return (short) two(whole(place, 2));
  }

  public ByteBuffer putShort(short value) {
    two(room(2, -1), value);
    return this;
  }

  public ByteBuffer putShort(int place, short value) {
    writable();
    two(whole(place, 2), value);
    return this;
  }

  public ShortBuffer asShortBuffer() {
    ShortBuffer view = new ShortBuffer(null, bytes(), 0, (end - at) / 2);
    view.locked = locked;
    view.direct = direct;
    return view;
  }

  public int getInt() {
    return four(next(4));
  }

  public int getInt(int place) {
    return four(whole(place, 4));
  }

  public ByteBuffer putInt(int value) {
    four(room(4, -1), value);
    return this;
  }

  public ByteBuffer putInt(int place, int value) {
    writable();
    four(whole(place, 4), value);
    return this;
  }

  public IntBuffer asIntBuffer() {
    IntBuffer view = new IntBuffer(null, bytes(), 0, (end - at) / 4);
    view.locked = locked;
    view.direct = direct;
    return view;
  }

  public long getLong() {
    return eight(next(8));
  }

  public long getLong(int place) {
    return eight(whole(place, 8));
  }

  public ByteBuffer putLong(long value) {
    eight(room(8, -1), value);
    return this;
  }

  public ByteBuffer putLong(int place, long value) {
    writable();
    eight(whole(place, 8), value);
    return this;
  }

  public LongBuffer asLongBuffer() {
    LongBuffer view = new LongBuffer(null, bytes(), 0, (end - at) / 8);
    view.locked = locked;
    view.direct = direct;
    return view;
  }

  public float getFloat() {
    return Float.intBitsToFloat(four(next(4)));
  }

  public float getFloat(int place) {
    return Float.intBitsToFloat(four(whole(place, 4)));
  }

  public ByteBuffer putFloat(float value) {
    four(room(4, -1), Float.floatToRawIntBits(value));
    return this;
  }

  public ByteBuffer putFloat(int place, float value) {
    writable();
    four(whole(place, 4), Float.floatToRawIntBits(value));
    return this;
  }

  public FloatBuffer asFloatBuffer() {
    FloatBuffer view = new FloatBuffer(null, bytes(), 0, (end - at) / 4);
    view.locked = locked;
    view.direct = direct;
    return view;
  }

  public double getDouble() {
    return ByteParts.real(this, next(8));
  }

  public double getDouble(int place) {
    return ByteParts.real(this, whole(place, 8));
  }

  public ByteBuffer putDouble(double value) {
    ByteParts.real(this, room(8, -1), value);
    return this;
  }

  public ByteBuffer putDouble(int place, double value) {
    writable();
    ByteParts.real(this, whole(place, 8), value);
    return this;
  }

  public DoubleBuffer asDoubleBuffer() {
    DoubleBuffer view = new DoubleBuffer(null, bytes(), 0, (end - at) / 8);
    view.locked = locked;
    view.direct = direct;
    return view;
  }

  public int hashCode() {
    int hash = 1;
    for (int i = end - 1; i >= at; i--) hash = 31 * hash + (int) load(i);
    return hash;
  }

  /** How many items from the positions on are the same. */
  private int alike(ByteBuffer other) {
    int count = Math.min(end - at, other.end - other.at), i = 0;
    while (i < count && load(at + i) == other.load(other.at + i)) i++;
    return i;
  }

  public int mismatch(ByteBuffer other) {
    int same = alike(other);
    return same == end - at && same == other.end - other.at ? -1 : same;
  }

  public boolean equals(Object other) {
    if (this == other) return true;
    return other instanceof ByteBuffer && end - at == ((ByteBuffer) other).end - ((ByteBuffer) other).at && mismatch((ByteBuffer) other) < 0;
  }

  public int compareTo(ByteBuffer other) {
    int i = alike(other);
    return i < end - at && i < other.end - other.at ? Byte.compare(load(at + i), other.load(other.at + i)) : end - at - (other.end - other.at);
  }

  public String toString() {
    return "java.nio." + (direct ? "DirectByteBuffer" : "HeapByteBuffer") + (locked ? "R" : "") + "[pos=" + at + " lim=" + end + " cap=" + size + "]";
  }
}
