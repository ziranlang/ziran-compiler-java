package java.math;

/** How many digits a result has, and how it is rounded to them. */
public final class MathContext {
  public static final MathContext UNLIMITED = new MathContext(0, RoundingMode.HALF_UP);
  public static final MathContext DECIMAL32 = new MathContext(7, RoundingMode.HALF_EVEN);
  public static final MathContext DECIMAL64 = new MathContext(16, RoundingMode.HALF_EVEN);
  public static final MathContext DECIMAL128 = new MathContext(34, RoundingMode.HALF_EVEN);

  private final int precision;
  private final RoundingMode mode;

  public MathContext(int precision) {
    this(precision, RoundingMode.HALF_UP);
  }

  public MathContext(int precision, RoundingMode mode) {
    if (precision < 0) throw new IllegalArgumentException("Digits < 0");
    if (mode == null) throw new NullPointerException("null RoundingMode");
    this.precision = precision;
    this.mode = mode;
  }

  public MathContext(String text) {
    if (text == null) throw new NullPointerException("null String");
    int space = text.indexOf(' ');
    if (!text.startsWith("precision=") || space < 0 || !text.startsWith("roundingMode=", space + 1)) {
      throw new IllegalArgumentException("bad string format");
    }
    int digits;
    RoundingMode named;
    try {
      digits = Integer.parseInt(text.substring(10, space));
      named = RoundingMode.valueOf(text.substring(space + 14));
    } catch (RuntimeException e) {
      throw new IllegalArgumentException("bad string format");
    }
    if (digits < 0) throw new IllegalArgumentException("Digits < 0");
    precision = digits;
    mode = named;
  }

  public int getPrecision() {
    return precision;
  }

  public RoundingMode getRoundingMode() {
    return mode;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof MathContext && ((MathContext) other).precision == precision
        && ((MathContext) other).mode == mode;
  }

  @Override
  public int hashCode() {
    return precision + mode.ordinal() * 59;
  }

  @Override
  public String toString() {
    return "precision=" + precision + " roundingMode=" + mode;
  }
}
