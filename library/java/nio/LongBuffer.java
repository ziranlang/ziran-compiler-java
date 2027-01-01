package java.nio;

import java.nio.ByteOrder;

public class LongBuffer extends Buffer implements Comparable<LongBuffer> {
  private final long[] items;
  /** The bytes that this shows, if it has no items of its own. */
  private final ByteBuffer bytes;

  LongBuffer(long[] items, ByteBuffer bytes, int offset, int size) {
    super(offset, size);
    this.items = items;
    this.bytes = bytes;
  }

  public static LongBuffer allocate(int size) {
    return new LongBuffer(new long[room(size)], null, 0, size);
  }

  public static LongBuffer wrap(long[] data, int start, int count) {
    if (start < 0 || count < 0 || start > data.length - count) throw new IndexOutOfBoundsException();
    LongBuffer buffer = new LongBuffer(data, null, 0, data.length);
    buffer.end = start + count;
    buffer.at = start;
    return buffer;
  }

  public static LongBuffer wrap(long[] data) {
    return wrap(data, 0, data.length);
  }

  private LongBuffer part(int from, int count) {
    LongBuffer part = new LongBuffer(items, bytes, offset + from * (bytes == null ? 1 : 8), count);
    part.locked = locked;
    part.direct = direct;
    return part;
  }

  public LongBuffer slice() {
    return part(at, end - at);
  }

  public LongBuffer slice(int from, int count) {
    range(from, count, end);
    return part(from, count);
  }

  public LongBuffer duplicate() {
    LongBuffer copy = part(0, size);
    copy.same(this);
    return copy;
  }

  public LongBuffer asReadOnlyBuffer() {
    LongBuffer copy = duplicate();
    copy.locked = true;
    return copy;
  }

  private long load(int place) {
    return items != null ? items[offset + place] : bytes.eight(offset + 8 * place);
  }

  private void store(int place, long value) {
    if (items != null) items[offset + place] = value;
    else bytes.eight(offset + 8 * place, value);
  }

  public long get() {
    if (at >= end) throw new BufferUnderflowException();
    return load(at++);
  }

  public long get(int place) {
    return load(inside(place));
  }

  public LongBuffer get(long[] target, int start, int count) {
    range(start, count, target.length);
    if (count > end - at) throw new BufferUnderflowException();
    for (int i = 0; i < count; i++) target[start + i] = load(at + i);
    at += count;
    return this;
  }

  public LongBuffer get(long[] target) {
    return get(target, 0, target.length);
  }

  public LongBuffer get(int place, long[] target, int start, int count) {
    range(place, count, end);
    range(start, count, target.length);
    for (int i = 0; i < count; i++) target[start + i] = load(place + i);
    return this;
  }

  public LongBuffer get(int place, long[] target) {
    return get(place, target, 0, target.length);
  }

  public LongBuffer put(long value) {
    writable();
    if (at >= end) throw new BufferOverflowException();
    store(at++, value);
    return this;
  }

  public LongBuffer put(int place, long value) {
    writable();
    store(inside(place), value);
    return this;
  }

  public LongBuffer put(long[] source, int start, int count) {
    writable();
    range(start, count, source.length);
    if (count > end - at) throw new BufferOverflowException();
    for (int i = 0; i < count; i++) store(at + i, source[start + i]);
    at += count;
    return this;
  }

  public LongBuffer put(long[] source) {
    return put(source, 0, source.length);
  }

  public LongBuffer put(int place, long[] source, int start, int count) {
    range(place, count, end);
    range(start, count, source.length);
    writable();
    for (int i = 0; i < count; i++) store(place + i, source[start + i]);
    return this;
  }

  public LongBuffer put(int place, long[] source) {
    return put(place, source, 0, source.length);
  }

  /** Copies also when both share their items. */
  private void copy(int place, LongBuffer source, int from, int count) {
    long[] held = new long[count];
    for (int i = 0; i < count; i++) held[i] = source.load(from + i);
    for (int i = 0; i < count; i++) store(place + i, held[i]);
  }

  public LongBuffer put(LongBuffer source) {
    if (source == this) throw new IllegalArgumentException("The source buffer is this buffer");
    writable();
    int count = source.end - source.at;
    if (count > end - at) throw new BufferOverflowException();
    copy(at, source, source.at, count);
    at += count;
    source.at += count;
    return this;
  }

  public LongBuffer put(int place, LongBuffer source, int from, int count) {
    range(place, count, end);
    range(from, count, source.end);
    writable();
    copy(place, source, from, count);
    return this;
  }

  public LongBuffer compact() {
    writable();
    int count = end - at;
    for (int i = 0; i < count; i++) store(i, load(at + i));
    at = count;
    end = size;
    marked = -1;
    return this;
  }

  public LongBuffer position(int place) {
    super.position(place);
    return this;
  }

  public LongBuffer limit(int place) {
    super.limit(place);
    return this;
  }

  public LongBuffer mark() {
    super.mark();
    return this;
  }

  public LongBuffer reset() {
    super.reset();
    return this;
  }

  public LongBuffer clear() {
    super.clear();
    return this;
  }

  public LongBuffer flip() {
    super.flip();
    return this;
  }

  public LongBuffer rewind() {
    super.rewind();
    return this;
  }

  public final boolean hasArray() {
    return items != null && !direct && !locked;
  }

  public final long[] array() {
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
  private int alike(LongBuffer other) {
    int count = Math.min(end - at, other.end - other.at), i = 0;
    while (i < count && load(at + i) == other.load(other.at + i)) i++;
    return i;
  }

  public int mismatch(LongBuffer other) {
    int same = alike(other);
    return same == end - at && same == other.end - other.at ? -1 : same;
  }

  public boolean equals(Object other) {
    if (this == other) return true;
    return other instanceof LongBuffer && end - at == ((LongBuffer) other).end - ((LongBuffer) other).at && mismatch((LongBuffer) other) < 0;
  }

  public int compareTo(LongBuffer other) {
    int i = alike(other);
    return i < end - at && i < other.end - other.at ? Long.compare(load(at + i), other.load(other.at + i)) : end - at - (other.end - other.at);
  }

  private String name() {
    if (items != null) return "HeapLongBuffer" + (locked ? "R" : "");
    if (direct) return "DirectLongBuffer" + (locked ? "R" : "") + (order() == ByteOrder.nativeOrder() ? "U" : "S");
    return "ByteBufferAsLongBuffer" + (locked ? "R" : "") + (order() == ByteOrder.BIG_ENDIAN ? "B" : "L");
  }

  public String toString() {
    return "java.nio." + name() + "[pos=" + at + " lim=" + end + " cap=" + size + "]";
  }
}
