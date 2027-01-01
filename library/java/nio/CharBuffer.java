package java.nio;

import java.nio.ByteOrder;

import java.io.IOException;
import java.util.stream.IntStream;

public class CharBuffer extends Buffer implements Comparable<CharBuffer>, Appendable, CharSequence, Readable {
  private final char[] items;
  /** The bytes that this shows, if it has no items of its own. */
  private final ByteBuffer bytes;
  /** What this shows, if it was made from a text. */
  private CharSequence text;

  CharBuffer(char[] items, ByteBuffer bytes, int offset, int size) {
    super(offset, size);
    this.items = items;
    this.bytes = bytes;
  }

  public static CharBuffer allocate(int size) {
    return new CharBuffer(new char[room(size)], null, 0, size);
  }

  public static CharBuffer wrap(char[] data, int start, int count) {
    if (start < 0 || count < 0 || start > data.length - count) throw new IndexOutOfBoundsException();
    CharBuffer buffer = new CharBuffer(data, null, 0, data.length);
    buffer.end = start + count;
    buffer.at = start;
    return buffer;
  }

  public static CharBuffer wrap(char[] data) {
    return wrap(data, 0, data.length);
  }

  public static CharBuffer wrap(CharSequence text, int start, int end) {
    if (start < 0 || end < start || end > text.length()) throw new IndexOutOfBoundsException();
    CharBuffer buffer = new CharBuffer(null, null, 0, text.length());
    buffer.text = text;
    buffer.locked = true;
    buffer.end = end;
    buffer.at = start;
    return buffer;
  }

  public static CharBuffer wrap(CharSequence text) {
    return wrap(text, 0, text.length());
  }

  private CharBuffer part(int from, int count) {
    CharBuffer part = new CharBuffer(items, bytes, offset + from * (bytes == null ? 1 : 2), count);
    part.locked = locked;
    part.direct = direct;
    part.text = text;
    return part;
  }

  public CharBuffer slice() {
    return part(at, end - at);
  }

  public CharBuffer slice(int from, int count) {
    range(from, count, end);
    return part(from, count);
  }

  public CharBuffer duplicate() {
    CharBuffer copy = part(0, size);
    copy.same(this);
    return copy;
  }

  public CharBuffer asReadOnlyBuffer() {
    CharBuffer copy = duplicate();
    copy.locked = true;
    return copy;
  }

  private char load(int place) {
    return text != null ? text.charAt(offset + place) : items != null ? items[offset + place] : (char) bytes.two(offset + 2 * place);
  }

  private void store(int place, char value) {
    if (items != null) items[offset + place] = value;
    else bytes.two(offset + 2 * place, value);
  }

  public char get() {
    if (at >= end) throw new BufferUnderflowException();
    return load(at++);
  }

  public char get(int place) {
    return load(inside(place));
  }

  public CharBuffer get(char[] target, int start, int count) {
    range(start, count, target.length);
    if (count > end - at) throw new BufferUnderflowException();
    for (int i = 0; i < count; i++) target[start + i] = load(at + i);
    at += count;
    return this;
  }

  public CharBuffer get(char[] target) {
    return get(target, 0, target.length);
  }

  public CharBuffer get(int place, char[] target, int start, int count) {
    range(place, count, end);
    range(start, count, target.length);
    for (int i = 0; i < count; i++) target[start + i] = load(place + i);
    return this;
  }

  public CharBuffer get(int place, char[] target) {
    return get(place, target, 0, target.length);
  }

  public CharBuffer put(char value) {
    writable();
    if (at >= end) throw new BufferOverflowException();
    store(at++, value);
    return this;
  }

  public CharBuffer put(int place, char value) {
    writable();
    store(inside(place), value);
    return this;
  }

  public CharBuffer put(char[] source, int start, int count) {
    writable();
    range(start, count, source.length);
    if (count > end - at) throw new BufferOverflowException();
    for (int i = 0; i < count; i++) store(at + i, source[start + i]);
    at += count;
    return this;
  }

  public CharBuffer put(char[] source) {
    return put(source, 0, source.length);
  }

  public CharBuffer put(int place, char[] source, int start, int count) {
    range(place, count, end);
    range(start, count, source.length);
    writable();
    for (int i = 0; i < count; i++) store(place + i, source[start + i]);
    return this;
  }

  public CharBuffer put(int place, char[] source) {
    return put(place, source, 0, source.length);
  }

  /** Copies also when both share their items. */
  private void copy(int place, CharBuffer source, int from, int count) {
    char[] held = new char[count];
    for (int i = 0; i < count; i++) held[i] = source.load(from + i);
    for (int i = 0; i < count; i++) store(place + i, held[i]);
  }

  public CharBuffer put(CharBuffer source) {
    if (source == this) throw new IllegalArgumentException("The source buffer is this buffer");
    writable();
    int count = source.end - source.at;
    if (count > end - at) throw new BufferOverflowException();
    copy(at, source, source.at, count);
    at += count;
    source.at += count;
    return this;
  }

  public CharBuffer put(int place, CharBuffer source, int from, int count) {
    range(place, count, end);
    range(from, count, source.end);
    writable();
    copy(place, source, from, count);
    return this;
  }

  public CharBuffer compact() {
    writable();
    int count = end - at;
    for (int i = 0; i < count; i++) store(i, load(at + i));
    at = count;
    end = size;
    marked = -1;
    return this;
  }

  public CharBuffer position(int place) {
    super.position(place);
    return this;
  }

  public CharBuffer limit(int place) {
    super.limit(place);
    return this;
  }

  public CharBuffer mark() {
    super.mark();
    return this;
  }

  public CharBuffer reset() {
    super.reset();
    return this;
  }

  public CharBuffer clear() {
    super.clear();
    return this;
  }

  public CharBuffer flip() {
    super.flip();
    return this;
  }

  public CharBuffer rewind() {
    super.rewind();
    return this;
  }

  public final boolean hasArray() {
    return items != null && !locked;
  }

  public final char[] array() {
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
  private int alike(CharBuffer other) {
    int count = Math.min(end - at, other.end - other.at), i = 0;
    while (i < count && load(at + i) == other.load(other.at + i)) i++;
    return i;
  }

  public int mismatch(CharBuffer other) {
    int same = alike(other);
    return same == end - at && same == other.end - other.at ? -1 : same;
  }

  public boolean equals(Object other) {
    if (this == other) return true;
    return other instanceof CharBuffer && end - at == ((CharBuffer) other).end - ((CharBuffer) other).at && mismatch((CharBuffer) other) < 0;
  }

  public int compareTo(CharBuffer other) {
    int i = alike(other);
    return i < end - at && i < other.end - other.at ? Character.compare(load(at + i), other.load(other.at + i)) : end - at - (other.end - other.at);
  }

  public CharBuffer put(String source, int start, int end) {
    if (start < 0 || end < start || end > source.length()) throw new IndexOutOfBoundsException("Range [" + start + ", " + end + ") out of bounds for length " + source.length());
    writable();
    if (end - start > remaining()) throw new BufferOverflowException();
    for (int i = start; i < end; i++) store(at++, source.charAt(i));
    return this;
  }

  public final CharBuffer put(String source) {
    return put(source, 0, source.length());
  }

  public CharBuffer append(CharSequence text) {
    return put(text == null ? "null" : text.toString());
  }

  public CharBuffer append(CharSequence text, int start, int end) {
    return put((text == null ? "null" : text.toString()).substring(start, end));
  }

  public CharBuffer append(char value) {
    return put(value);
  }

  public int read(CharBuffer target) throws IOException {
    int room = target.remaining(), count = Math.min(remaining(), room);
    if (remaining() == 0) return -1;
    for (int i = 0; i < count; i++) target.put(get());
    return count;
  }

  public final int length() {
    return end - at;
  }

  public final boolean isEmpty() {
    return at == end;
  }

  public final char charAt(int place) {
    return load(at + inside(place, end - at));
  }

  public CharBuffer subSequence(int from, int to) {
    span(from, to, end - at);
    CharBuffer part = duplicate();
    part.end = at + to;
    part.at = at + from;
    return part;
  }

  public IntStream chars() {
    return toString().chars();
  }

  public String toString() {
    if (text != null) return text.toString().substring(offset + at, offset + end);
    if (items != null) return new String(items, offset + at, end - at);
    StringBuilder result = new StringBuilder();
    for (int i = at; i < end; i++) result.append(load(i));
    return result.toString();
  }
}
