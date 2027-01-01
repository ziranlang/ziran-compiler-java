package java.nio.charset;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;

public class CharsetEncoder {
  private final Coder coder;
  private final Charset charset;
  private final float average, most;
  private byte[] replacement;
  private boolean begun;

  CharsetEncoder(Charset charset) {
    this(charset, new float[] {1.1f, 1, 1, 2, 2, 2, 4, 4, 4}[charset.set], new float[] {3, 1, 1, 4, 2, 2, 4, 4, 4}[charset.set], unknown(charset.set));
  }

  protected CharsetEncoder(Charset charset, float averageBytesPerChar, float maxBytesPerChar) {
    this(charset, averageBytesPerChar, maxBytesPerChar, new byte[] {'?'});
  }

  protected CharsetEncoder(Charset charset, float averageBytesPerChar, float maxBytesPerChar, byte[] replacement) {
    if (averageBytesPerChar <= 0) throw new IllegalArgumentException("Non-positive averageBytesPerChar");
    if (maxBytesPerChar <= 0) throw new IllegalArgumentException("Non-positive maxBytesPerChar");
    this.charset = charset;
    coder = new Coder(charset);
    average = averageBytesPerChar;
    most = maxBytesPerChar;
    this.replacement = replacement;
  }

  /** What stands for a character that the set does not have. */
  private static byte[] unknown(int set) {
    if (set < Charset.UTF16) return new byte[] {'?'};
    if (set < Charset.UTF32) return set == Charset.UTF16LE ? new byte[] {-3, -1} : new byte[] {-1, -3};
    return set == Charset.UTF32LE ? new byte[] {-3, -1, 0, 0} : new byte[] {0, 0, -1, -3};
  }

  public final Charset charset() {
    return charset;
  }

  public final byte[] replacement() {
    return replacement.clone();
  }

  public final CharsetEncoder replaceWith(byte[] bytes) {
    if (bytes == null) throw new IllegalArgumentException("Null replacement");
    if (bytes.length == 0) throw new IllegalArgumentException("Empty replacement");
    if (bytes.length > most) throw new IllegalArgumentException("Replacement too long");
    if (!isLegalReplacement(bytes)) throw new IllegalArgumentException("Illegal replacement");
    replacement = bytes.clone();
    return this;
  }

  public boolean isLegalReplacement(byte[] bytes) {
    CoderResult result = charset.newDecoder().decode(ByteBuffer.wrap(bytes), CharBuffer.allocate(bytes.length + 1), true);
    return !result.isError();
  }

  public CodingErrorAction malformedInputAction() {
    return coder.malformed;
  }

  public final CharsetEncoder onMalformedInput(CodingErrorAction action) {
    coder.malformed = Coder.given(action);
    return this;
  }

  public CodingErrorAction unmappableCharacterAction() {
    return coder.unmappable;
  }

  public final CharsetEncoder onUnmappableCharacter(CodingErrorAction action) {
    coder.unmappable = Coder.given(action);
    return this;
  }

  public final float averageBytesPerChar() {
    return average;
  }

  public final float maxBytesPerChar() {
    return most;
  }

  public final CharsetEncoder reset() {
    implReset();
    coder.state = Coder.RESET;
    return this;
  }

  protected void implReset() {
    begun = false;
  }

  protected CoderResult implFlush(ByteBuffer out) {
    return CoderResult.UNDERFLOW;
  }

  public final CoderResult flush(ByteBuffer out) {
    if (coder.state == Coder.FLUSHED) return CoderResult.UNDERFLOW;
    if (coder.state != Coder.ENDED) coder.move(false, Coder.FLUSHED);
    CoderResult result = implFlush(out);
    if (result.isUnderflow()) coder.state = Coder.FLUSHED;
    return result;
  }

  public final CoderResult encode(CharBuffer in, ByteBuffer out, boolean endOfInput) {
    coder.code(endOfInput);
    for (;;) {
      CoderResult result = encodeLoop(in, out);
      if (result.isOverflow()) return result;
      if (result.isUnderflow()) {
        if (!endOfInput || !in.hasRemaining()) return result;
        result = CoderResult.malformedForLength(in.remaining());
      }
      CodingErrorAction action = coder.action(result);
      if (action == CodingErrorAction.REPORT) return result;
      if (action == CodingErrorAction.REPLACE) {
        if (out.remaining() < replacement.length) return CoderResult.OVERFLOW;
        out.put(replacement);
      }
      in.position(in.position() + result.length());
    }
  }

  public final ByteBuffer encode(CharBuffer in) throws CharacterCodingException {
    int size = (int) (in.remaining() * average);
    ByteBuffer out = ByteBuffer.allocate(size);
    if (size == 0 && in.remaining() == 0) return out;
    reset();
    for (;;) {
      CoderResult result = in.hasRemaining() ? encode(in, out, true) : CoderResult.UNDERFLOW;
      if (result.isUnderflow()) result = flush(out);
      if (result.isUnderflow()) break;
      if (result.isOverflow()) {
        size = 2 * size + 1;
        ByteBuffer more = ByteBuffer.allocate(size);
        out.flip();
        more.put(out);
        out = more;
      } else result.throwException();
    }
    out.flip();
    return out;
  }

  private static void pair(ByteBuffer out, int unit, boolean little) {
    out.put((byte) (little ? unit : unit >> 8));
    out.put((byte) (little ? unit >> 8 : unit));
  }

  protected CoderResult encodeLoop(CharBuffer in, ByteBuffer out) {
    int set = charset.set;
    boolean little = set == Charset.UTF16LE || set == Charset.UTF32LE;
    for (int at = in.position(), left; (left = in.limit() - at) > 0; in.position(at)) {
      int unit = in.get(at), point = unit, used = 1;
      if (unit >= 0xD800 && unit <= 0xDFFF) {
        if (unit >= 0xDC00) return CoderResult.malformedForLength(1);
        if (left < 2) return CoderResult.UNDERFLOW;
        int low = in.get(at + 1);
        if (low < 0xDC00 || low > 0xDFFF) return CoderResult.malformedForLength(1);
        if (set == Charset.ASCII || set == Charset.LATIN1) return CoderResult.unmappableForLength(2);
        point = 65536 + ((unit & 1023) << 10 | low & 1023);
        used = 2;
      } else if (set == Charset.ASCII && unit > 127 || set == Charset.LATIN1 && unit > 255) return CoderResult.unmappableForLength(1);
      if (set >= Charset.UTF16) {
        boolean mark = set == Charset.UTF16 && !begun;
        if (out.remaining() < (set >= Charset.UTF32 ? 4 : 2 * used + (mark ? 2 : 0))) return CoderResult.OVERFLOW;
        if (mark) pair(out, 0xFEFF, false);
        begun = true;
        if (set >= Charset.UTF32) {
          pair(out, little ? point & 65535 : point >> 16, little);
          pair(out, little ? point >> 16 : point & 65535, little);
        } else {
          pair(out, unit, little);
          if (used == 2) pair(out, in.get(at + 1), little);
        }
      } else if (point < 128 || set == Charset.LATIN1) {
        if (!out.hasRemaining()) return CoderResult.OVERFLOW;
        out.put((byte) point);
      } else {
        int size = point < 2048 ? 2 : point < 65536 ? 3 : 4;
        if (out.remaining() < size) return CoderResult.OVERFLOW;
        out.put((byte) ((size == 2 ? 192 : size == 3 ? 224 : 240) | point >> 6 * (size - 1)));
        for (int i = size - 2; i >= 0; i--) out.put((byte) (128 | point >> 6 * i & 63));
      }
      at += used;
    }
    return CoderResult.UNDERFLOW;
  }

  private boolean can(CharBuffer text) {
    if (coder.state == Coder.FLUSHED) reset();
    else if (coder.state != Coder.RESET) coder.move(false, Coder.CODING);
    CodingErrorAction malformed = coder.malformed, unmappable = coder.unmappable;
    try {
      onMalformedInput(CodingErrorAction.REPORT);
      onUnmappableCharacter(CodingErrorAction.REPORT);
      encode(text);
      return true;
    } catch (CharacterCodingException error) {
      return false;
    } finally {
      onMalformedInput(malformed);
      onUnmappableCharacter(unmappable);
      reset();
    }
  }

  public boolean canEncode(char value) {
    return can(CharBuffer.wrap(new char[] {value}));
  }

  public boolean canEncode(CharSequence text) {
    return can(CharBuffer.wrap(text));
  }
}
