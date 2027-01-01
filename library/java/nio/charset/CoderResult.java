package java.nio.charset;

import java.nio.BufferOverflowException;
import java.nio.BufferUnderflowException;
import java.util.ArrayList;
import java.util.List;

public class CoderResult {
  private static final int ROOM = 1, MALFORMED = 2, UNMAPPABLE = 3;
  public static final CoderResult UNDERFLOW = new CoderResult(0, 0), OVERFLOW = new CoderResult(ROOM, 0);
  private static final List<CoderResult> known = new ArrayList<>();
  private final int kind, length;

  private CoderResult(int kind, int length) {
    this.kind = kind;
    this.length = length;
  }

  private static CoderResult of(int kind, int length) {
    if (length <= 0) throw new IllegalArgumentException("Non-positive length");
    for (CoderResult result : known) if (result.kind == kind && result.length == length) return result;
    CoderResult result = new CoderResult(kind, length);
    known.add(result);
    return result;
  }

  public static CoderResult malformedForLength(int length) {
    return of(MALFORMED, length);
  }

  public static CoderResult unmappableForLength(int length) {
    return of(UNMAPPABLE, length);
  }

  public boolean isUnderflow() {
    return kind == 0;
  }

  public boolean isOverflow() {
    return kind == ROOM;
  }

  public boolean isError() {
    return kind >= MALFORMED;
  }

  public boolean isMalformed() {
    return kind == MALFORMED;
  }

  public boolean isUnmappable() {
    return kind == UNMAPPABLE;
  }

  public int length() {
    if (!isError()) throw new UnsupportedOperationException();
    return length;
  }

  public void throwException() throws CharacterCodingException {
    if (kind == 0) throw new BufferUnderflowException();
    if (kind == ROOM) throw new BufferOverflowException();
    if (kind == MALFORMED) throw new MalformedInputException(length);
    throw new UnmappableCharacterException(length);
  }

  public String toString() {
    String name = kind == 0 ? "UNDERFLOW" : kind == ROOM ? "OVERFLOW" : kind == MALFORMED ? "MALFORMED" : "UNMAPPABLE";
    return isError() ? name + "[" + length + "]" : name;
  }
}
