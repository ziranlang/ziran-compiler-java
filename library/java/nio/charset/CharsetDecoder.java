package java.nio.charset;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;

public class CharsetDecoder {
  private final Coder coder;
  private final Charset charset;
  private final float average, most;
  private String replacement = "\uFFFD";
  private boolean begun, little;
  /** The character that the last step found. */
  private int point;

  CharsetDecoder(Charset charset) {
    this(charset, charset.set >= Charset.UTF32 ? 0.25f : charset.set >= Charset.UTF16 ? 0.5f : 1, 1);
  }

  protected CharsetDecoder(Charset charset, float averageCharsPerByte, float maxCharsPerByte) {
    if (averageCharsPerByte <= 0) throw new IllegalArgumentException("Non-positive averageCharsPerByte");
    if (maxCharsPerByte <= 0) throw new IllegalArgumentException("Non-positive maxCharsPerByte");
    this.charset = charset;
    coder = new Coder(charset);
    average = averageCharsPerByte;
    most = maxCharsPerByte;
  }

  public final Charset charset() {
    return charset;
  }

  public final String replacement() {
    return replacement;
  }

  public final CharsetDecoder replaceWith(String text) {
    if (text == null) throw new IllegalArgumentException("Null replacement");
    if (text.length() == 0) throw new IllegalArgumentException("Empty replacement");
    if (text.length() > most) throw new IllegalArgumentException("Replacement too long");
    replacement = text;
    return this;
  }

  public CodingErrorAction malformedInputAction() {
    return coder.malformed;
  }

  public final CharsetDecoder onMalformedInput(CodingErrorAction action) {
    coder.malformed = Coder.given(action);
    return this;
  }

  public CodingErrorAction unmappableCharacterAction() {
    return coder.unmappable;
  }

  public final CharsetDecoder onUnmappableCharacter(CodingErrorAction action) {
    coder.unmappable = Coder.given(action);
    return this;
  }

  public final float averageCharsPerByte() {
    return average;
  }

  public final float maxCharsPerByte() {
    return most;
  }

  public boolean isAutoDetecting() {
    return false;
  }

  public boolean isCharsetDetected() {
    throw new UnsupportedOperationException();
  }

  public Charset detectedCharset() {
    throw new UnsupportedOperationException();
  }

  public final CharsetDecoder reset() {
    implReset();
    coder.state = Coder.RESET;
    return this;
  }

  protected void implReset() {
    begun = false;
  }

  protected CoderResult implFlush(CharBuffer out) {
    return CoderResult.UNDERFLOW;
  }

  public final CoderResult flush(CharBuffer out) {
    if (coder.state == Coder.FLUSHED) return CoderResult.UNDERFLOW;
    if (coder.state != Coder.ENDED) coder.move(false, Coder.FLUSHED);
    CoderResult result = implFlush(out);
    if (result.isUnderflow()) coder.state = Coder.FLUSHED;
    return result;
  }

  public final CoderResult decode(ByteBuffer in, CharBuffer out, boolean endOfInput) {
    coder.code(endOfInput);
    for (;;) {
      CoderResult result = decodeLoop(in, out);
      if (result.isOverflow()) return result;
      if (result.isUnderflow()) {
        if (!endOfInput || !in.hasRemaining()) return result;
        result = CoderResult.malformedForLength(in.remaining());
      }
      CodingErrorAction action = coder.action(result);
      if (action == CodingErrorAction.REPORT) return result;
      if (action == CodingErrorAction.REPLACE) {
        if (out.remaining() < replacement.length()) return CoderResult.OVERFLOW;
        out.put(replacement);
      }
      in.position(in.position() + result.length());
    }
  }

  public final CharBuffer decode(ByteBuffer in) throws CharacterCodingException {
    int size = (int) (in.remaining() * average);
    CharBuffer out = CharBuffer.allocate(size);
    if (size == 0 && in.remaining() == 0) return out;
    reset();
    for (;;) {
      CoderResult result = in.hasRemaining() ? decode(in, out, true) : CoderResult.UNDERFLOW;
      if (result.isUnderflow()) result = flush(out);
      if (result.isUnderflow()) break;
      if (result.isOverflow()) {
        size = 2 * size + 1;
        CharBuffer more = CharBuffer.allocate(size);
        out.flip();
        more.put(out);
        out = more;
      } else result.throwException();
    }
    out.flip();
    return out;
  }

  protected CoderResult decodeLoop(ByteBuffer in, CharBuffer out) {
    for (int at = in.position(), left; (left = in.limit() - at) > 0; in.position(at)) {
      int size = charset.set >= Charset.UTF32 ? four(in, at, left) : charset.set >= Charset.UTF16 ? two(in, at, left) : one(in, at, left);
      if (size == 0) return CoderResult.UNDERFLOW;
      if (size < 0) return CoderResult.malformedForLength(-size);
      if (point >= 0) {
        if (out.remaining() < (point > 65535 ? 2 : 1)) return CoderResult.OVERFLOW;
        if (point > 65535) {
          out.put((char) (0xD800 | point - 65536 >> 10));
          out.put((char) (0xDC00 | point & 1023));
        } else out.put((char) point);
      }
      begun = true;
      at += size;
    }
    return CoderResult.UNDERFLOW;
  }

  private static boolean follows(int part) {
    return (part & 192) == 128;
  }

  /** The number of bytes of the next character, below zero for bytes that are none, and zero if some are missing. */
  private int one(ByteBuffer in, int at, int left) {
    int first = in.get(at) & 255;
    point = first;
    if (first < 128 || charset.set == Charset.LATIN1) return 1;
    if (charset.set == Charset.ASCII || first < 0xC2 || first > 0xF4) return -1;
    int size = first < 0xE0 ? 2 : first < 0xF0 ? 3 : 4;
    if (left < 2) return 0;
    int second = in.get(at + 1) & 255;
    if (!follows(second) || (first == 0xE0 && second < 0xA0) || (first == 0xF0 && second < 0x90) || (first == 0xF4 && second > 0x8F)) return -1;
    point = (first & (size == 2 ? 31 : size == 3 ? 15 : 7)) << 6 | second & 63;
    for (int i = 2; i < size; i++) {
      if (left <= i) return 0;
      int part = in.get(at + i) & 255;
      if (!follows(part)) return -i;
      point = point << 6 | part & 63;
    }
    return size == 3 && point >= 0xD800 && point <= 0xDFFF ? -3 : size;
  }

  private int pair(ByteBuffer in, int at) {
    int first = in.get(at) & 255, second = in.get(at + 1) & 255;
    return little ? second << 8 | first : first << 8 | second;
  }

  private int two(ByteBuffer in, int at, int left) {
    if (left < 2) return 0;
    if (!begun) {
      little = charset.set == Charset.UTF16LE;
      int mark = pair(in, at);
      if (charset.set == Charset.UTF16 && (mark == 0xFEFF || mark == 0xFFFE)) {
        little = mark == 0xFFFE;
        point = -1;
        return 2;
      }
    }
    point = pair(in, at);
    if (point < 0xD800 || point > 0xDFFF) return 2;
    if (point >= 0xDC00) return -2;
    if (left < 4) return 0;
    int low = pair(in, at + 2);
    if (low < 0xDC00 || low > 0xDFFF) return -4;
    point = 65536 + ((point & 1023) << 10 | low & 1023);
    return 4;
  }

  private int four(ByteBuffer in, int at, int left) {
    if (left < 4) return 0;
    if (!begun) {
      little = charset.set == Charset.UTF32LE;
      int high = pair(in, at), low = pair(in, at + 2);
      if (charset.set == Charset.UTF32 && (high == 0 && low == 0xFEFF || high == 0xFFFE && low == 0)) {
        little = high != 0;
        point = -1;
        return 4;
      }
    }
    int first = pair(in, at), second = pair(in, at + 2), high = little ? second : first;
    point = high << 16 | (little ? first : second);
    return high > 16 || (point >= 0xD800 && point <= 0xDFFF) ? -4 : 4;
  }
}
