package java.nio;

import java.nio.ByteOrder;

public class FloatBuffer extends Buffer implements Comparable<FloatBuffer> {
  private final float[] items;
  /** The bytes that this shows, if it has no items of its own. */
  private final ByteBuffer bytes;

  FloatBuffer(float[] items, ByteBuffer bytes, int offset, int size) {
    super(offset, size);
    this.items = items;
    this.bytes = bytes;
  }

  public static FloatBuffer allocate(int size) {
    return new FloatBuffer(new float[room(size)], null, 0, size);
  }

  public static FloatBuffer wrap(float[] data, int start, int count) {
    if (start < 0 || count < 0 || start > data.length - count) throw new IndexOutOfBoundsException();
    FloatBuffer buffer = new FloatBuffer(data, null, 0, data.length);
    buffer.end = start + count;
    buffer.at = start;
    return buffer;
  }

  public static FloatBuffer wrap(float[] data) {
    return wrap(data, 0, data.length);
  }

  private FloatBuffer part(int from, int count) {
    FloatBuffer part = new FloatBuffer(items, bytes, offset + from * (bytes == null ? 1 : 4), count);
    part.locked = locked;
    part.direct = direct;
    return part;
  }

  public FloatBuffer slice() {
    return part(at, end - at);
  }

  public FloatBuffer slice(int from, int count) {
    range(from, count, end);
    return part(from, count);
  }

  public FloatBuffer duplicate() {
    FloatBuffer copy = part(0, size);
    copy.same(this);
    return copy;
  }

  public FloatBuffer asReadOnlyBuffer() {
    FloatBuffer copy = duplicate();
    copy.locked = true;
    return copy;
  }

  private float load(int place) {
    return items != null ? items[offset + place] : Float.intBitsToFloat(bytes.four(offset + 4 * place));
  }

  private void store(int place, float value) {
    if (items != null) items[offset + place] = value;
    else bytes.four(offset + 4 * place, Float.floatToRawIntBits(value));
  }

  public float get() {
    if (at >= end) throw new BufferUnderflowException();
    return load(at++);
  }

  public float get(int place) {
    return load(inside(place));
  }

  public FloatBuffer get(float[] target, int start, int count) {
    range(start, count, target.length);
    if (count > end - at) throw new BufferUnderflowException();
    for (int i = 0; i < count; i++) target[start + i] = load(at + i);
    at += count;
    return this;
  }

  public FloatBuffer get(float[] target) {
    return get(target, 0, target.length);
  }

  public FloatBuffer get(int place, float[] target, int start, int count) {
    range(place, count, end);
    range(start, count, target.length);
    for (int i = 0; i < count; i++) target[start + i] = load(place + i);
    return this;
  }

  public FloatBuffer get(int place, float[] target) {
    return get(place, target, 0, target.length);
  }

  public FloatBuffer put(float value) {
    writable();
    if (at >= end) throw new BufferOverflowException();
    store(at++, value);
    return this;
  }

  public FloatBuffer put(int place, float value) {
    writable();
    store(inside(place), value);
    return this;
  }

  public FloatBuffer put(float[] source, int start, int count) {
    writable();
    range(start, count, source.length);
    if (count > end - at) throw new BufferOverflowException();
    for (int i = 0; i < count; i++) store(at + i, source[start + i]);
    at += count;
    return this;
  }

  public FloatBuffer put(float[] source) {
    return put(source, 0, source.length);
  }

  public FloatBuffer put(int place, float[] source, int start, int count) {
    range(place, count, end);
    range(start, count, source.length);
    writable();
    for (int i = 0; i < count; i++) store(place + i, source[start + i]);
    return this;
  }

  public FloatBuffer put(int place, float[] source) {
    return put(place, source, 0, source.length);
  }

  /** Copies also when both share their items. */
  private void copy(int place, FloatBuffer source, int from, int count) {
    float[] held = new float[count];
    for (int i = 0; i < count; i++) held[i] = source.load(from + i);
    for (int i = 0; i < count; i++) store(place + i, held[i]);
  }

  public FloatBuffer put(FloatBuffer source) {
    if (source == this) throw new IllegalArgumentException("The source buffer is this buffer");
    writable();
    int count = source.end - source.at;
    if (count > end - at) throw new BufferOverflowException();
    copy(at, source, source.at, count);
    at += count;
    source.at += count;
    return this;
  }

  public FloatBuffer put(int place, FloatBuffer source, int from, int count) {
    range(place, count, end);
    range(from, count, source.end);
    writable();
    copy(place, source, from, count);
    return this;
  }

  public FloatBuffer compact() {
    writable();
    int count = end - at;
    for (int i = 0; i < count; i++) store(i, load(at + i));
    at = count;
    end = size;
    marked = -1;
    return this;
  }

  public FloatBuffer position(int place) {
    super.position(place);
    return this;
  }

  public FloatBuffer limit(int place) {
    super.limit(place);
    return this;
  }

  public FloatBuffer mark() {
    super.mark();
    return this;
  }

  public FloatBuffer reset() {
    super.reset();
    return this;
  }

  public FloatBuffer clear() {
    super.clear();
    return this;
  }

  public FloatBuffer flip() {
    super.flip();
    return this;
  }

  public FloatBuffer rewind() {
    super.rewind();
    return this;
  }

  public final boolean hasArray() {
    return items != null && !direct && !locked;
  }

  public final float[] array() {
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
  private int alike(FloatBuffer other) {
    int count = Math.min(end - at, other.end - other.at), i = 0;
    while (i < count && (load(at + i) == other.load(other.at + i) || Float.isNaN(load(at + i)) && Float.isNaN(other.load(other.at + i)))) i++;
    return i;
  }

  public int mismatch(FloatBuffer other) {
    int same = alike(other);
    return same == end - at && same == other.end - other.at ? -1 : same;
  }

  public boolean equals(Object other) {
    if (this == other) return true;
    return other instanceof FloatBuffer && end - at == ((FloatBuffer) other).end - ((FloatBuffer) other).at && mismatch((FloatBuffer) other) < 0;
  }

  public int compareTo(FloatBuffer other) {
    int i = alike(other);
    return i < end - at && i < other.end - other.at ? Float.compare(load(at + i), other.load(other.at + i)) : end - at - (other.end - other.at);
  }

  private String name() {
    if (items != null) return "HeapFloatBuffer" + (locked ? "R" : "");
    if (direct) return "DirectFloatBuffer" + (locked ? "R" : "") + (order() == ByteOrder.nativeOrder() ? "U" : "S");
    return "ByteBufferAsFloatBuffer" + (locked ? "R" : "") + (order() == ByteOrder.BIG_ENDIAN ? "B" : "L");
  }

  public String toString() {
    return "java.nio." + name() + "[pos=" + at + " lim=" + end + " cap=" + size + "]";
  }
}
