package java.nio;

import java.nio.ByteOrder;

public class IntBuffer extends Buffer implements Comparable<IntBuffer> {
  private final int[] items;
  /** The bytes that this shows, if it has no items of its own. */
  private final ByteBuffer bytes;

  IntBuffer(int[] items, ByteBuffer bytes, int offset, int size) {
    super(offset, size);
    this.items = items;
    this.bytes = bytes;
  }

  public static IntBuffer allocate(int size) {
    return new IntBuffer(new int[room(size)], null, 0, size);
  }

  public static IntBuffer wrap(int[] data, int start, int count) {
    if (start < 0 || count < 0 || start > data.length - count) throw new IndexOutOfBoundsException();
    IntBuffer buffer = new IntBuffer(data, null, 0, data.length);
    buffer.end = start + count;
    buffer.at = start;
    return buffer;
  }

  public static IntBuffer wrap(int[] data) {
    return wrap(data, 0, data.length);
  }

  private IntBuffer part(int from, int count) {
    IntBuffer part = new IntBuffer(items, bytes, offset + from * (bytes == null ? 1 : 4), count);
    part.locked = locked;
    part.direct = direct;
    return part;
  }

  public IntBuffer slice() {
    return part(at, end - at);
  }

  public IntBuffer slice(int from, int count) {
    range(from, count, end);
    return part(from, count);
  }

  public IntBuffer duplicate() {
    IntBuffer copy = part(0, size);
    copy.same(this);
    return copy;
  }

  public IntBuffer asReadOnlyBuffer() {
    IntBuffer copy = duplicate();
    copy.locked = true;
    return copy;
  }

  private int load(int place) {
    return items != null ? items[offset + place] : bytes.four(offset + 4 * place);
  }

  private void store(int place, int value) {
    if (items != null) items[offset + place] = value;
    else bytes.four(offset + 4 * place, value);
  }

  public int get() {
    if (at >= end) throw new BufferUnderflowException();
    return load(at++);
  }

  public int get(int place) {
    return load(inside(place));
  }

  public IntBuffer get(int[] target, int start, int count) {
    range(start, count, target.length);
    if (count > end - at) throw new BufferUnderflowException();
    for (int i = 0; i < count; i++) target[start + i] = load(at + i);
    at += count;
    return this;
  }

  public IntBuffer get(int[] target) {
    return get(target, 0, target.length);
  }

  public IntBuffer get(int place, int[] target, int start, int count) {
    range(place, count, end);
    range(start, count, target.length);
    for (int i = 0; i < count; i++) target[start + i] = load(place + i);
    return this;
  }

  public IntBuffer get(int place, int[] target) {
    return get(place, target, 0, target.length);
  }

  public IntBuffer put(int value) {
    writable();
    if (at >= end) throw new BufferOverflowException();
    store(at++, value);
    return this;
  }

  public IntBuffer put(int place, int value) {
    writable();
    store(inside(place), value);
    return this;
  }

  public IntBuffer put(int[] source, int start, int count) {
    writable();
    range(start, count, source.length);
    if (count > end - at) throw new BufferOverflowException();
    for (int i = 0; i < count; i++) store(at + i, source[start + i]);
    at += count;
    return this;
  }

  public IntBuffer put(int[] source) {
    return put(source, 0, source.length);
  }

  public IntBuffer put(int place, int[] source, int start, int count) {
    range(place, count, end);
    range(start, count, source.length);
    writable();
    for (int i = 0; i < count; i++) store(place + i, source[start + i]);
    return this;
  }

  public IntBuffer put(int place, int[] source) {
    return put(place, source, 0, source.length);
  }

  /** Copies also when both share their items. */
  private void copy(int place, IntBuffer source, int from, int count) {
    int[] held = new int[count];
    for (int i = 0; i < count; i++) held[i] = source.load(from + i);
    for (int i = 0; i < count; i++) store(place + i, held[i]);
  }

  public IntBuffer put(IntBuffer source) {
    if (source == this) throw new IllegalArgumentException("The source buffer is this buffer");
    writable();
    int count = source.end - source.at;
    if (count > end - at) throw new BufferOverflowException();
    copy(at, source, source.at, count);
    at += count;
    source.at += count;
    return this;
  }

  public IntBuffer put(int place, IntBuffer source, int from, int count) {
    range(place, count, end);
    range(from, count, source.end);
    writable();
    copy(place, source, from, count);
    return this;
  }

  public IntBuffer compact() {
    writable();
    int count = end - at;
    for (int i = 0; i < count; i++) store(i, load(at + i));
    at = count;
    end = size;
    marked = -1;
    return this;
  }

  public IntBuffer position(int place) {
    super.position(place);
    return this;
  }

  public IntBuffer limit(int place) {
    super.limit(place);
    return this;
  }

  public IntBuffer mark() {
    super.mark();
    return this;
  }

  public IntBuffer reset() {
    super.reset();
    return this;
  }

  public IntBuffer clear() {
    super.clear();
    return this;
  }

  public IntBuffer flip() {
    super.flip();
    return this;
  }

  public IntBuffer rewind() {
    super.rewind();
    return this;
  }

  public final boolean hasArray() {
    return items != null && !direct && !locked;
  }

  public final int[] array() {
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
  private int alike(IntBuffer other) {
    int count = Math.min(end - at, other.end - other.at), i = 0;
    while (i < count && load(at + i) == other.load(other.at + i)) i++;
    return i;
  }

  public int mismatch(IntBuffer other) {
    int same = alike(other);
    return same == end - at && same == other.end - other.at ? -1 : same;
  }

  public boolean equals(Object other) {
    if (this == other) return true;
    return other instanceof IntBuffer && end - at == ((IntBuffer) other).end - ((IntBuffer) other).at && mismatch((IntBuffer) other) < 0;
  }

  public int compareTo(IntBuffer other) {
    int i = alike(other);
    return i < end - at && i < other.end - other.at ? Integer.compare(load(at + i), other.load(other.at + i)) : end - at - (other.end - other.at);
  }

  private String name() {
    if (items != null) return "HeapIntBuffer" + (locked ? "R" : "");
    if (direct) return "DirectIntBuffer" + (locked ? "R" : "") + (order() == ByteOrder.nativeOrder() ? "U" : "S");
    return "ByteBufferAsIntBuffer" + (locked ? "R" : "") + (order() == ByteOrder.BIG_ENDIAN ? "B" : "L");
  }

  public String toString() {
    return "java.nio." + name() + "[pos=" + at + " lim=" + end + " cap=" + size + "]";
  }
}
