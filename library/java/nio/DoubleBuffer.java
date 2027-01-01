package java.nio;

import java.nio.ByteOrder;

public class DoubleBuffer extends Buffer implements Comparable<DoubleBuffer> {
  private final double[] items;
  /** The bytes that this shows, if it has no items of its own. */
  private final ByteBuffer bytes;

  DoubleBuffer(double[] items, ByteBuffer bytes, int offset, int size) {
    super(offset, size);
    this.items = items;
    this.bytes = bytes;
  }

  public static DoubleBuffer allocate(int size) {
    return new DoubleBuffer(new double[room(size)], null, 0, size);
  }

  public static DoubleBuffer wrap(double[] data, int start, int count) {
    if (start < 0 || count < 0 || start > data.length - count) throw new IndexOutOfBoundsException();
    DoubleBuffer buffer = new DoubleBuffer(data, null, 0, data.length);
    buffer.end = start + count;
    buffer.at = start;
    return buffer;
  }

  public static DoubleBuffer wrap(double[] data) {
    return wrap(data, 0, data.length);
  }

  private DoubleBuffer part(int from, int count) {
    DoubleBuffer part = new DoubleBuffer(items, bytes, offset + from * (bytes == null ? 1 : 8), count);
    part.locked = locked;
    part.direct = direct;
    return part;
  }

  public DoubleBuffer slice() {
    return part(at, end - at);
  }

  public DoubleBuffer slice(int from, int count) {
    range(from, count, end);
    return part(from, count);
  }

  public DoubleBuffer duplicate() {
    DoubleBuffer copy = part(0, size);
    copy.same(this);
    return copy;
  }

  public DoubleBuffer asReadOnlyBuffer() {
    DoubleBuffer copy = duplicate();
    copy.locked = true;
    return copy;
  }

  private double load(int place) {
    return items != null ? items[offset + place] : ByteParts.real(bytes, offset + 8 * place);
  }

  private void store(int place, double value) {
    if (items != null) items[offset + place] = value;
    else ByteParts.real(bytes, offset + 8 * place, value);
  }

  public double get() {
    if (at >= end) throw new BufferUnderflowException();
    return load(at++);
  }

  public double get(int place) {
    return load(inside(place));
  }

  public DoubleBuffer get(double[] target, int start, int count) {
    range(start, count, target.length);
    if (count > end - at) throw new BufferUnderflowException();
    for (int i = 0; i < count; i++) target[start + i] = load(at + i);
    at += count;
    return this;
  }

  public DoubleBuffer get(double[] target) {
    return get(target, 0, target.length);
  }

  public DoubleBuffer get(int place, double[] target, int start, int count) {
    range(place, count, end);
    range(start, count, target.length);
    for (int i = 0; i < count; i++) target[start + i] = load(place + i);
    return this;
  }

  public DoubleBuffer get(int place, double[] target) {
    return get(place, target, 0, target.length);
  }

  public DoubleBuffer put(double value) {
    writable();
    if (at >= end) throw new BufferOverflowException();
    store(at++, value);
    return this;
  }

  public DoubleBuffer put(int place, double value) {
    writable();
    store(inside(place), value);
    return this;
  }

  public DoubleBuffer put(double[] source, int start, int count) {
    writable();
    range(start, count, source.length);
    if (count > end - at) throw new BufferOverflowException();
    for (int i = 0; i < count; i++) store(at + i, source[start + i]);
    at += count;
    return this;
  }

  public DoubleBuffer put(double[] source) {
    return put(source, 0, source.length);
  }

  public DoubleBuffer put(int place, double[] source, int start, int count) {
    range(place, count, end);
    range(start, count, source.length);
    writable();
    for (int i = 0; i < count; i++) store(place + i, source[start + i]);
    return this;
  }

  public DoubleBuffer put(int place, double[] source) {
    return put(place, source, 0, source.length);
  }

  /** Copies also when both share their items. */
  private void copy(int place, DoubleBuffer source, int from, int count) {
    double[] held = new double[count];
    for (int i = 0; i < count; i++) held[i] = source.load(from + i);
    for (int i = 0; i < count; i++) store(place + i, held[i]);
  }

  public DoubleBuffer put(DoubleBuffer source) {
    if (source == this) throw new IllegalArgumentException("The source buffer is this buffer");
    writable();
    int count = source.end - source.at;
    if (count > end - at) throw new BufferOverflowException();
    copy(at, source, source.at, count);
    at += count;
    source.at += count;
    return this;
  }

  public DoubleBuffer put(int place, DoubleBuffer source, int from, int count) {
    range(place, count, end);
    range(from, count, source.end);
    writable();
    copy(place, source, from, count);
    return this;
  }

  public DoubleBuffer compact() {
    writable();
    int count = end - at;
    for (int i = 0; i < count; i++) store(i, load(at + i));
    at = count;
    end = size;
    marked = -1;
    return this;
  }

  public DoubleBuffer position(int place) {
    super.position(place);
    return this;
  }

  public DoubleBuffer limit(int place) {
    super.limit(place);
    return this;
  }

  public DoubleBuffer mark() {
    super.mark();
    return this;
  }

  public DoubleBuffer reset() {
    super.reset();
    return this;
  }

  public DoubleBuffer clear() {
    super.clear();
    return this;
  }

  public DoubleBuffer flip() {
    super.flip();
    return this;
  }

  public DoubleBuffer rewind() {
    super.rewind();
    return this;
  }

  public final boolean hasArray() {
    return items != null && !direct && !locked;
  }

  public final double[] array() {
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
  private int alike(DoubleBuffer other) {
    int count = Math.min(end - at, other.end - other.at), i = 0;
    while (i < count && (load(at + i) == other.load(other.at + i) || Double.isNaN(load(at + i)) && Double.isNaN(other.load(other.at + i)))) i++;
    return i;
  }

  public int mismatch(DoubleBuffer other) {
    int same = alike(other);
    return same == end - at && same == other.end - other.at ? -1 : same;
  }

  public boolean equals(Object other) {
    if (this == other) return true;
    return other instanceof DoubleBuffer && end - at == ((DoubleBuffer) other).end - ((DoubleBuffer) other).at && mismatch((DoubleBuffer) other) < 0;
  }

  public int compareTo(DoubleBuffer other) {
    int i = alike(other);
    return i < end - at && i < other.end - other.at ? Double.compare(load(at + i), other.load(other.at + i)) : end - at - (other.end - other.at);
  }

  private String name() {
    if (items != null) return "HeapDoubleBuffer" + (locked ? "R" : "");
    if (direct) return "DirectDoubleBuffer" + (locked ? "R" : "") + (order() == ByteOrder.nativeOrder() ? "U" : "S");
    return "ByteBufferAsDoubleBuffer" + (locked ? "R" : "") + (order() == ByteOrder.BIG_ENDIAN ? "B" : "L");
  }

  public String toString() {
    return "java.nio." + name() + "[pos=" + at + " lim=" + end + " cap=" + size + "]";
  }
}
