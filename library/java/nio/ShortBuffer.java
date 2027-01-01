package java.nio;

import java.nio.ByteOrder;

public class ShortBuffer extends Buffer implements Comparable<ShortBuffer> {
  private final short[] items;
  /** The bytes that this shows, if it has no items of its own. */
  private final ByteBuffer bytes;

  ShortBuffer(short[] items, ByteBuffer bytes, int offset, int size) {
    super(offset, size);
    this.items = items;
    this.bytes = bytes;
  }

  public static ShortBuffer allocate(int size) {
    return new ShortBuffer(new short[room(size)], null, 0, size);
  }

  public static ShortBuffer wrap(short[] data, int start, int count) {
    if (start < 0 || count < 0 || start > data.length - count) throw new IndexOutOfBoundsException();
    ShortBuffer buffer = new ShortBuffer(data, null, 0, data.length);
    buffer.end = start + count;
    buffer.at = start;
    return buffer;
  }

  public static ShortBuffer wrap(short[] data) {
    return wrap(data, 0, data.length);
  }

  private ShortBuffer part(int from, int count) {
    ShortBuffer part = new ShortBuffer(items, bytes, offset + from * (bytes == null ? 1 : 2), count);
    part.locked = locked;
    part.direct = direct;
    return part;
  }

  public ShortBuffer slice() {
    return part(at, end - at);
  }

  public ShortBuffer slice(int from, int count) {
    range(from, count, end);
    return part(from, count);
  }

  public ShortBuffer duplicate() {
    ShortBuffer copy = part(0, size);
    copy.same(this);
    return copy;
  }

  public ShortBuffer asReadOnlyBuffer() {
    ShortBuffer copy = duplicate();
    copy.locked = true;
    return copy;
  }

  private short load(int place) {
    return items != null ? items[offset + place] : (short) bytes.two(offset + 2 * place);
  }

  private void store(int place, short value) {
    if (items != null) items[offset + place] = value;
    else bytes.two(offset + 2 * place, value);
  }

  public short get() {
    if (at >= end) throw new BufferUnderflowException();
    return load(at++);
  }

  public short get(int place) {
    return load(inside(place));
  }

  public ShortBuffer get(short[] target, int start, int count) {
    range(start, count, target.length);
    if (count > end - at) throw new BufferUnderflowException();
    for (int i = 0; i < count; i++) target[start + i] = load(at + i);
    at += count;
    return this;
  }

  public ShortBuffer get(short[] target) {
    return get(target, 0, target.length);
  }

  public ShortBuffer get(int place, short[] target, int start, int count) {
    range(place, count, end);
    range(start, count, target.length);
    for (int i = 0; i < count; i++) target[start + i] = load(place + i);
    return this;
  }

  public ShortBuffer get(int place, short[] target) {
    return get(place, target, 0, target.length);
  }

  public ShortBuffer put(short value) {
    writable();
    if (at >= end) throw new BufferOverflowException();
    store(at++, value);
    return this;
  }

  public ShortBuffer put(int place, short value) {
    writable();
    store(inside(place), value);
    return this;
  }

  public ShortBuffer put(short[] source, int start, int count) {
    writable();
    range(start, count, source.length);
    if (count > end - at) throw new BufferOverflowException();
    for (int i = 0; i < count; i++) store(at + i, source[start + i]);
    at += count;
    return this;
  }

  public ShortBuffer put(short[] source) {
    return put(source, 0, source.length);
  }

  public ShortBuffer put(int place, short[] source, int start, int count) {
    range(place, count, end);
    range(start, count, source.length);
    writable();
    for (int i = 0; i < count; i++) store(place + i, source[start + i]);
    return this;
  }

  public ShortBuffer put(int place, short[] source) {
    return put(place, source, 0, source.length);
  }

  /** Copies also when both share their items. */
  private void copy(int place, ShortBuffer source, int from, int count) {
    short[] held = new short[count];
    for (int i = 0; i < count; i++) held[i] = source.load(from + i);
    for (int i = 0; i < count; i++) store(place + i, held[i]);
  }

  public ShortBuffer put(ShortBuffer source) {
    if (source == this) throw new IllegalArgumentException("The source buffer is this buffer");
    writable();
    int count = source.end - source.at;
    if (count > end - at) throw new BufferOverflowException();
    copy(at, source, source.at, count);
    at += count;
    source.at += count;
    return this;
  }

  public ShortBuffer put(int place, ShortBuffer source, int from, int count) {
    range(place, count, end);
    range(from, count, source.end);
    writable();
    copy(place, source, from, count);
    return this;
  }

  public ShortBuffer compact() {
    writable();
    int count = end - at;
    for (int i = 0; i < count; i++) store(i, load(at + i));
    at = count;
    end = size;
    marked = -1;
    return this;
  }

  public ShortBuffer position(int place) {
    super.position(place);
    return this;
  }

  public ShortBuffer limit(int place) {
    super.limit(place);
    return this;
  }

  public ShortBuffer mark() {
    super.mark();
    return this;
  }

  public ShortBuffer reset() {
    super.reset();
    return this;
  }

  public ShortBuffer clear() {
    super.clear();
    return this;
  }

  public ShortBuffer flip() {
    super.flip();
    return this;
  }

  public ShortBuffer rewind() {
    super.rewind();
    return this;
  }

  public final boolean hasArray() {
    return items != null && !direct && !locked;
  }

  public final short[] array() {
    if (items == null || direct) throw new UnsupportedOperationException();
    writable();
    return items;
  }

  public final int arrayOffset() {
    if (items == null || direct) throw new UnsupportedOperationException();
    writable();
    return offset;
  }

  public ByteOrder order() {
    return bytes == null ? ByteOrder.nativeOrder() : bytes.order();
  }

  public int hashCode() {
    int hash = 1;
    for (int i = end - 1; i >= at; i--) hash = 31 * hash + (int) load(i);
    return hash;
  }

  /** How many items from the positions on are the same. */
  private int alike(ShortBuffer other) {
    int count = Math.min(end - at, other.end - other.at), i = 0;
    while (i < count && load(at + i) == other.load(other.at + i)) i++;
    return i;
  }

  public int mismatch(ShortBuffer other) {
    int same = alike(other);
    return same == end - at && same == other.end - other.at ? -1 : same;
  }

  public boolean equals(Object other) {
    if (this == other) return true;
    return other instanceof ShortBuffer && end - at == ((ShortBuffer) other).end - ((ShortBuffer) other).at && mismatch((ShortBuffer) other) < 0;
  }

  public int compareTo(ShortBuffer other) {
    int i = alike(other);
    return i < end - at && i < other.end - other.at ? Short.compare(load(at + i), other.load(other.at + i)) : end - at - (other.end - other.at);
  }

  private String name() {
    if (items != null) return "HeapShortBuffer" + (locked ? "R" : "");
    if (direct) return "DirectShortBuffer" + (locked ? "R" : "") + (order() == ByteOrder.nativeOrder() ? "U" : "S");
    return "ByteBufferAsShortBuffer" + (locked ? "R" : "") + (order() == ByteOrder.BIG_ENDIAN ? "B" : "L");
  }

  public String toString() {
    return "java.nio." + name() + "[pos=" + at + " lim=" + end + " cap=" + size + "]";
  }
}
