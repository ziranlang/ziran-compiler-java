package java.util;

public class IllegalFormatCodePointException extends IllegalFormatException {
  private final int $point;

  public IllegalFormatCodePointException(int point) {
    super("Code point = 0x" + Integer.toHexString(point));
    $point = point;
  }

  public int getCodePoint() {
    return $point;
  }
}
