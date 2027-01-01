package java.math;

/** What becomes of digits that a result has no place for. */
public enum RoundingMode {
  UP,
  DOWN,
  CEILING,
  FLOOR,
  HALF_UP,
  HALF_DOWN,
  HALF_EVEN,
  UNNECESSARY;

  public static RoundingMode valueOf(int mode) {
    if (mode < 0 || mode > 7) {
      throw new IllegalArgumentException("argument out of range");
    }
    return values()[mode];
  }
}
