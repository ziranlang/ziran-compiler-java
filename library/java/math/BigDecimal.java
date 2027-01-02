package java.math;

import java.util.FormatDigits;

/** A decimal number of any size: a whole number and how many of its digits are behind the point. */
public class BigDecimal implements Comparable<BigDecimal>, FormatDigits {
  public static final BigDecimal ZERO = new BigDecimal(BigInteger.ZERO, 0);
  public static final BigDecimal ONE = new BigDecimal(BigInteger.ONE, 0);
  public static final BigDecimal TWO = new BigDecimal(BigInteger.TWO, 0);
  public static final BigDecimal TEN = new BigDecimal(BigInteger.TEN, 0);

  public static final int ROUND_UP = 0;
  public static final int ROUND_DOWN = 1;
  public static final int ROUND_CEILING = 2;
  public static final int ROUND_FLOOR = 3;
  public static final int ROUND_HALF_UP = 4;
  public static final int ROUND_HALF_DOWN = 5;
  public static final int ROUND_HALF_EVEN = 6;
  public static final int ROUND_UNNECESSARY = 7;

  private static final BigInteger FIVE = BigInteger.valueOf(5);

  private final BigInteger digits;
  private final int scale;

  public BigDecimal(BigInteger digits, int scale) {
    if (digits == null) throw new NullPointerException();
    this.digits = digits;
    this.scale = scale;
  }

  private BigDecimal(BigDecimal same) {
    digits = same.digits;
    scale = same.scale;
  }

  public BigDecimal(BigInteger digits) {
    this(digits, 0);
  }

  public BigDecimal(BigInteger digits, MathContext context) {
    this(new BigDecimal(digits, 0).round(context));
  }

  public BigDecimal(BigInteger digits, int scale, MathContext context) {
    this(new BigDecimal(digits, scale).round(context));
  }

  public BigDecimal(int value) {
    this(BigInteger.valueOf(value), 0);
  }

  public BigDecimal(int value, MathContext context) {
    this(new BigDecimal(BigInteger.valueOf(value), 0).round(context));
  }

  public BigDecimal(long value) {
    this(BigInteger.valueOf(value), 0);
  }

  public BigDecimal(long value, MathContext context) {
    this(new BigDecimal(BigInteger.valueOf(value), 0).round(context));
  }

  public BigDecimal(double value) {
    this(exact(value));
  }

  public BigDecimal(double value, MathContext context) {
    this(exact(value).round(context));
  }

  public BigDecimal(String text) {
    this(read(text));
  }

  public BigDecimal(String text, MathContext context) {
    this(read(text).round(context));
  }

  public BigDecimal(char[] text) {
    this(read(new String(text)));
  }

  public BigDecimal(char[] text, MathContext context) {
    this(read(new String(text)).round(context));
  }

  public BigDecimal(char[] text, int from, int length) {
    this(read(part(text, from, length)));
  }

  public BigDecimal(char[] text, int from, int length, MathContext context) {
    this(read(part(text, from, length)).round(context));
  }

  private static String part(char[] text, int from, int length) {
    if (from < 0 || length < 0 || from > text.length - length) {
      throw new NumberFormatException("Bad offset or len arguments for char[] input.");
    }
    return new String(text, from, length);
  }

  /** The value of a double with all its digits. */
  private static BigDecimal exact(double value) {
    if (Double.isNaN(value) || Double.isInfinite(value)) throw new NumberFormatException("Infinite or NaN");
    if (value == 0) return new BigDecimal(BigInteger.ZERO, 0);
    int power = Math.getExponent(value) - 52;
    double whole = value < 0 ? -value : value;
    if (power < -1074) power = -1074;
    for (int left = -power; left != 0;) {
      int step = Math.max(-1000, Math.min(1000, left));
      whole = Math.scalb(whole, step);
      left -= step;
    }
    BigInteger digits = BigInteger.valueOf((int) (whole / 4294967296.0)).shiftLeft(32)
        .add(BigInteger.valueOf((int) (whole % 4294967296.0 / 2)).shiftLeft(1))
        .add(BigInteger.valueOf((int) (whole % 2)));
    int twos = digits.getLowestSetBit();
    digits = digits.shiftRight(twos);
    power += twos;
    if (value < 0) digits = digits.negate();
    return power >= 0 ? new BigDecimal(digits.shiftLeft(power), 0)
        : new BigDecimal(digits.multiply(FIVE.pow(-power)), -power);
  }

  private static BigDecimal read(String text) {
    int length = text.length(), at = 0, point = -1;
    if (length == 0) throw new NumberFormatException();
    boolean minus = text.charAt(0) == '-';
    if (minus || text.charAt(0) == '+') at++;
    StringBuilder digits = new StringBuilder(length);
    long exponent = 0;
    for (; at < length; at++) {
      char letter = text.charAt(at);
      if (letter == '.') {
        if (point >= 0) {
          throw new NumberFormatException("Character array contains more than one decimal point.");
        }
        point = digits.length();
      } else if (letter == 'e' || letter == 'E') {
        exponent = exponent(text, at + 1);
        break;
      } else {
        int digit = Character.digit(letter, 10);
        if (digit < 0) {
          throw new NumberFormatException("Character " + letter
              + " is neither a decimal digit number, decimal point, nor \"e\" notation exponential mark.");
        }
        digits.append((char) ('0' + digit));
      }
    }
    if (digits.length() == 0) throw new NumberFormatException("No digits found.");
    long scale = (point < 0 ? 0 : digits.length() - point) - exponent;
    if (scale > Integer.MAX_VALUE || scale < Integer.MIN_VALUE) {
      throw new NumberFormatException("Scale out of range.");
    }
    BigInteger value = new BigInteger(digits.toString());
    return new BigDecimal(minus ? value.negate() : value, (int) scale);
  }

  private static long exponent(String text, int at) {
    if (at == text.length()) throw new NumberFormatException();
    boolean minus = text.charAt(at) == '-';
    if (minus || text.charAt(at) == '+') at++;
    if (at == text.length()) throw new NumberFormatException();
    while (at < text.length() - 1 && Character.digit(text.charAt(at), 10) == 0) at++;
    if (text.length() - at > 10) throw new NumberFormatException("Too many nonzero exponent digits.");
    long value = 0;
    for (; at < text.length(); at++) {
      int digit = Character.digit(text.charAt(at), 10);
      if (digit < 0) throw new NumberFormatException("Not a digit.");
      value = 10 * value + digit;
    }
    return minus ? -value : value;
  }

  public static BigDecimal valueOf(long value) {
    return new BigDecimal(BigInteger.valueOf(value), 0);
  }

  public static BigDecimal valueOf(long digits, int scale) {
    return new BigDecimal(BigInteger.valueOf(digits), scale);
  }

  public static BigDecimal valueOf(double value) {
    return new BigDecimal(Double.toString(value));
  }

  /** The same as the constructor, for the frontend's own code. */
  public static BigDecimal $of(String text) {
    return new BigDecimal(text);
  }

  /** The digits for a conversion of String.format, or null when it is not for such numbers. */
  public String $digits(int conversion, int places) {
    if (signum() < 0) {
      String positive = negate().$digits(conversion, places);
      return positive == null ? null : "-" + positive;
    }
    if (conversion == 'f') return setScale(places, RoundingMode.HALF_UP).toPlainString();
    if (conversion == 'g') {
      int count = Math.max(1, places);
      BigDecimal value = round(new MathContext(count));
      int point = value.precision() - value.scale;
      if (signum() == 0 || (point > -4 && point <= count)) {
        return value.$digits('f', count - (signum() == 0 ? 1 : point));
      }
      return value.$digits('e', count - 1);
    }
    if (conversion != 'e') return null;
    BigDecimal value = round(new MathContext(places + 1));
    String number = value.digits.abs().toString();
    number += "0".repeat(places + 1 - number.length());
    long exponent = signum() == 0 ? 0 : (long) value.precision() - value.scale - 1;
    String power = Long.toString(Math.abs(exponent));
    return number.charAt(0) + (places > 0 ? "." + number.substring(1) : "") + (exponent < 0 ? "e-" : "e+") + (power.length() < 2 ? "0" : "") + power;
  }

  private static BigInteger ten(int exponent) {
    return BigInteger.TEN.pow(exponent);
  }

  private static int fit(long scale) {
    if (scale > Integer.MAX_VALUE) throw new ArithmeticException("Underflow");
    if (scale < Integer.MIN_VALUE) throw new ArithmeticException("Overflow");
    return (int) scale;
  }

  /** The digits with SCALE places, which are at least as many as now. */
  private BigInteger at(int scale) {
    return scale == this.scale ? digits : digits.multiply(ten(fit((long) scale - this.scale)));
  }

  /** A divided by B, rounded to a whole number. */
  private static BigInteger quotient(BigInteger a, BigInteger b, RoundingMode mode) {
    BigInteger[] parts = a.divideAndRemainder(b);
    if (parts[1].signum() == 0) return parts[0];
    boolean minus = a.signum() != b.signum(), up;
    int half = parts[1].abs().shiftLeft(1).compareTo(b.abs());
    switch (mode) {
      case UP:
        up = true;
        break;
      case DOWN:
        up = false;
        break;
      case CEILING:
        up = !minus;
        break;
      case FLOOR:
        up = minus;
        break;
      case UNNECESSARY:
        throw new ArithmeticException("Rounding necessary");
      default:
        up = half > 0 || (half == 0 && (mode == RoundingMode.HALF_UP
            || (mode == RoundingMode.HALF_EVEN && parts[0].testBit(0))));
    }
    return !up ? parts[0] : minus ? parts[0].subtract(BigInteger.ONE) : parts[0].add(BigInteger.ONE);
  }

  private static RoundingMode mode(int number) {
    if (number < 0 || number > 7) throw new IllegalArgumentException("Invalid rounding mode");
    return RoundingMode.valueOf(number);
  }

  public BigDecimal add(BigDecimal other) {
    int places = Math.max(scale, other.scale);
    return new BigDecimal(at(places).add(other.at(places)), places);
  }

  public BigDecimal add(BigDecimal other, MathContext context) {
    if (context.getPrecision() > 0 && (signum() == 0 || other.signum() == 0)) {
      int places = Math.max(scale, other.scale);
      if (signum() == 0 && other.signum() == 0) return new BigDecimal(BigInteger.ZERO, places);
      BigDecimal result = (signum() == 0 ? other : this).round(context);
      if (result.scale == places) return result;
      if (result.scale > places) return result.stripTo(places);
      int room = context.getPrecision() - result.precision();
      return result.setScale(room >= places - result.scale ? places : result.scale + room);
    }
    return add(other).round(context);
  }

  public BigDecimal subtract(BigDecimal other) {
    int places = Math.max(scale, other.scale);
    return new BigDecimal(at(places).subtract(other.at(places)), places);
  }

  public BigDecimal subtract(BigDecimal other, MathContext context) {
    return context.getPrecision() == 0 ? subtract(other) : add(other.negate(), context);
  }

  public BigDecimal multiply(BigDecimal other) {
    return new BigDecimal(digits.multiply(other.digits), fit((long) scale + other.scale));
  }

  public BigDecimal multiply(BigDecimal other, MathContext context) {
    return multiply(other).round(context);
  }

  private static ArithmeticException noDivision(BigDecimal value) {
    return new ArithmeticException(value.signum() == 0 ? "Division undefined" : "Division by zero");
  }

  public BigDecimal divide(BigDecimal other, int scale, RoundingMode mode) {
    long more = (long) scale - this.scale + other.scale;
    BigInteger a = more > 0 ? digits.multiply(ten(fit(more))) : digits;
    if (other.signum() == 0) {
      throw new ArithmeticException(a.bitLength() < 64 ? "/ by zero" : "BigInteger divide by zero");
    }
    BigInteger b = more < 0 ? other.digits.multiply(ten(fit(-more))) : other.digits;
    return new BigDecimal(quotient(a, b, mode), scale);
  }

  public BigDecimal divide(BigDecimal other, RoundingMode mode) {
    return divide(other, scale, mode);
  }

  public BigDecimal divide(BigDecimal other, int scale, int mode) {
    return divide(other, scale, mode(mode));
  }

  public BigDecimal divide(BigDecimal other, int mode) {
    return divide(other, scale, mode(mode));
  }

  /** The exact quotient. */
  public BigDecimal divide(BigDecimal other) {
    if (other.signum() == 0) throw noDivision(this);
    int places = (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, (long) scale - other.scale));
    if (signum() == 0) return new BigDecimal(BigInteger.ZERO, places);
    BigInteger common = digits.gcd(other.digits), a = digits.divide(common), b = other.digits.divide(common);
    if (b.signum() < 0) {
      a = a.negate();
      b = b.negate();
    }
    int twos = b.getLowestSetBit(), fives = 0;
    b = b.shiftRight(twos);
    while (b.compareTo(BigInteger.ONE) > 0) {
      BigInteger[] parts = b.divideAndRemainder(FIVE);
      if (parts[1].signum() != 0) {
        throw new ArithmeticException("Non-terminating decimal expansion; no exact representable decimal result.");
      }
      b = parts[0];
      fives++;
    }
    int more = Math.max(twos, fives);
    a = a.multiply(FIVE.pow(more - fives)).shiftLeft(more - twos);
    return new BigDecimal(a, fit((long) places + more));
  }

  public BigDecimal divide(BigDecimal other, MathContext context) {
    int precision = context.getPrecision();
    if (precision == 0) return divide(other);
    if (other.signum() == 0) throw noDivision(this);
    long places = (long) scale - other.scale;
    if (signum() == 0) return new BigDecimal(BigInteger.ZERO, fit(places));
    long more = precision + 3L - precision() + other.precision();
    BigInteger a = more > 0 ? digits.multiply(ten(fit(more))) : digits;
    BigInteger b = more < 0 ? other.digits.multiply(ten(fit(-more))) : other.digits;
    BigInteger[] parts = a.divideAndRemainder(b);
    boolean exact = parts[1].signum() == 0;
    if (!exact) {
      /* One more digit keeps what is left apart from a tie. */
      parts[0] = parts[0].multiply(BigInteger.TEN).add(BigInteger.valueOf(a.signum() * b.signum()));
      more++;
    }
    BigDecimal result = new BigDecimal(parts[0], fit(places + more)).round(context);
    return exact ? result.stripTo(places) : result;
  }

  public BigDecimal divideToIntegralValue(BigDecimal other) {
    int places = (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, (long) scale - other.scale));
    if (other.signum() == 0) throw noDivision(this);
    if (signum() == 0) return new BigDecimal(BigInteger.ZERO, places);
    BigDecimal whole = divide(other, 0, RoundingMode.DOWN);
    if (whole.signum() == 0) return new BigDecimal(BigInteger.ZERO, places);
    return places >= 0 ? whole.setScale(places) : whole.stripTo(places);
  }

  public BigDecimal divideToIntegralValue(BigDecimal other, MathContext context) {
    int precision = context.getPrecision();
    if (precision == 0 || abs().compareTo(other.abs()) < 0 || other.signum() == 0) {
      return divideToIntegralValue(other);
    }
    BigDecimal whole = divide(other, 0, RoundingMode.DOWN).stripTo(Integer.MIN_VALUE);
    if (whole.precision() > precision) throw new ArithmeticException("Division impossible");
    long places = (long) scale - other.scale;
    if (places > whole.scale) {
      return whole.setScale((int) Math.min(places, (long) whole.scale + precision - whole.precision()));
    }
    return whole;
  }

  public BigDecimal remainder(BigDecimal other) {
    return subtract(divideToIntegralValue(other).multiply(other));
  }

  public BigDecimal remainder(BigDecimal other, MathContext context) {
    return subtract(divideToIntegralValue(other, context).multiply(other));
  }

  public BigDecimal[] divideAndRemainder(BigDecimal other) {
    BigDecimal whole = divideToIntegralValue(other);
    return new BigDecimal[] {whole, subtract(whole.multiply(other))};
  }

  public BigDecimal[] divideAndRemainder(BigDecimal other, MathContext context) {
    BigDecimal whole = divideToIntegralValue(other, context);
    return new BigDecimal[] {whole, subtract(whole.multiply(other))};
  }

  /** The square root, with the scale nearest to half of this scale. */
  public BigDecimal sqrt(MathContext context) {
    if (signum() < 0) throw new ArithmeticException("Attempted square root of negative BigDecimal");
    int wanted = scale / 2, precision = context.getPrecision();
    if (signum() == 0) return new BigDecimal(BigInteger.ZERO, wanted);
    RoundingMode mode = context.getRoundingMode();
    boolean all = precision == 0 || mode == RoundingMode.UNNECESSARY;
    int top = Math.floorDiv(precision() - scale - 1, 2);
    BigDecimal even = stripTrailingZeros();
    int places = all ? Math.floorDiv(even.scale + 1, 2) : precision + 1 - top;
    int shift = 2 * places - scale;
    BigInteger number = shift > 0 ? digits.multiply(ten(shift)) : digits;
    BigInteger[] parts = number.divideAndRemainder(shift < 0 ? ten(-shift) : BigInteger.ONE);
    BigInteger root = parts[0].sqrt();
    if (parts[1].signum() == 0 && root.multiply(root).equals(parts[0])) {
      BigDecimal exact = new BigDecimal(root, places);
      if (mode == RoundingMode.UNNECESSARY && precision > 0 && exact.stripTrailingZeros().precision() > precision) {
        throw new ArithmeticException("Computed square root not exact.");
      }
      return exact.round(context).near(wanted, precision);
    }
    if (all) throw new ArithmeticException("Computed square root not exact.");
    return new BigDecimal(root.multiply(BigInteger.TEN).add(BigInteger.ONE), places + 1).round(context)
        .near(wanted, precision);
  }

  /** The same number with a scale as near to SCALE as PRECISION digits allow. */
  private BigDecimal near(int scale, int precision) {
    BigDecimal result = stripTo(scale);
    if (result.scale >= scale) return result;
    int room = precision == 0 ? scale - result.scale : Math.max(0, precision - result.precision());
    return result.setScale(Math.min(scale, result.scale + room));
  }

  public BigDecimal pow(int exponent) {
    if (exponent < 0 || exponent > 999999999) throw new ArithmeticException("Invalid operation");
    return new BigDecimal(digits.pow(exponent), fit((long) scale * exponent));
  }

  public BigDecimal pow(int exponent, MathContext context) {
    int precision = context.getPrecision();
    if (precision == 0) return pow(exponent);
    if (exponent < -999999999 || exponent > 999999999) throw new ArithmeticException("Invalid operation");
    if (exponent == 0) return ONE;
    int size = Math.abs(exponent), length = String.valueOf(size).length();
    if (length > precision) throw new ArithmeticException("Invalid operation");
    MathContext work = new MathContext(precision + length + 1, context.getRoundingMode());
    BigDecimal result = ONE;
    for (int i = 31 - Integer.numberOfLeadingZeros(size); i >= 0; i--) {
      result = result.multiply(result, work);
      if ((size >> i & 1) != 0) result = result.multiply(this, work);
    }
    return (exponent < 0 ? ONE.divide(result, work) : result).round(context);
  }

  public BigDecimal abs() {
    return signum() < 0 ? negate() : this;
  }

  public BigDecimal abs(MathContext context) {
    return abs().round(context);
  }

  public BigDecimal negate() {
    return new BigDecimal(digits.negate(), scale);
  }

  public BigDecimal negate(MathContext context) {
    return negate().round(context);
  }

  public BigDecimal plus() {
    return this;
  }

  public BigDecimal plus(MathContext context) {
    return round(context);
  }

  public BigDecimal round(MathContext context) {
    int precision = context.getPrecision();
    BigDecimal result = this;
    for (int more = precision(); precision > 0 && more > precision; more = result.precision()) {
      int places = fit((long) result.scale - (more - precision));
      result = new BigDecimal(quotient(result.digits, ten(more - precision), context.getRoundingMode()), places);
    }
    return result;
  }

  public int signum() {
    return digits.signum();
  }

  public int scale() {
    return scale;
  }

  public int precision() {
    return signum() == 0 ? 1 : digits.abs().toString().length();
  }

  public BigInteger unscaledValue() {
    return digits;
  }

  public BigDecimal setScale(int scale, RoundingMode mode) {
    if (scale == this.scale) return this;
    if (scale > this.scale) return new BigDecimal(at(scale), scale);
    return new BigDecimal(quotient(digits, ten(fit((long) this.scale - scale)), mode), scale);
  }

  public BigDecimal setScale(int scale, int mode) {
    return setScale(scale, mode(mode));
  }

  public BigDecimal setScale(int scale) {
    return setScale(scale, RoundingMode.UNNECESSARY);
  }

  public BigDecimal movePointLeft(int places) {
    return moved((long) scale + places);
  }

  public BigDecimal movePointRight(int places) {
    return moved((long) scale - places);
  }

  private BigDecimal moved(long scale) {
    BigDecimal result = new BigDecimal(digits, fit(scale));
    return result.scale < 0 ? result.setScale(0) : result;
  }

  public BigDecimal scaleByPowerOfTen(int places) {
    return new BigDecimal(digits, fit((long) scale - places));
  }

  /** Without zeros at the end, as far as the scale stays at least SCALE. */
  private BigDecimal stripTo(long scale) {
    BigInteger value = digits;
    int places = this.scale;
    while (places > scale && value.signum() != 0 && !value.testBit(0)) {
      BigInteger[] parts = value.divideAndRemainder(BigInteger.TEN);
      if (parts[1].signum() != 0) break;
      value = parts[0];
      places = fit((long) places - 1);
    }
    return places == this.scale ? this : new BigDecimal(value, places);
  }

  public BigDecimal stripTrailingZeros() {
    return signum() == 0 ? ZERO : stripTo(Integer.MIN_VALUE);
  }

  public BigDecimal ulp() {
    return new BigDecimal(BigInteger.ONE, scale);
  }

  public int compareTo(BigDecimal other) {
    if (scale == other.scale) return digits.compareTo(other.digits);
    int sign = signum();
    if (sign != other.signum()) return sign > other.signum() ? 1 : -1;
    if (sign == 0) return 0;
    /* The places before the point tell most numbers apart. */
    long whole = (long) precision() - scale, others = (long) other.precision() - other.scale;
    if (whole != others) return whole > others ? sign : -sign;
    int places = Math.max(scale, other.scale);
    return at(places).compareTo(other.at(places));
  }

  public BigDecimal min(BigDecimal other) {
    return compareTo(other) <= 0 ? this : other;
  }

  public BigDecimal max(BigDecimal other) {
    return compareTo(other) >= 0 ? this : other;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof BigDecimal && ((BigDecimal) other).scale == scale
        && digits.equals(((BigDecimal) other).digits);
  }

  @Override
  public int hashCode() {
    return 31 * digits.hashCode() + scale;
  }

  /** The number with an exponent that is a multiple of three, or any. */
  private String text(boolean thousands) {
    String number = digits.abs().toString(), sign = signum() < 0 ? "-" : "";
    int length = number.length();
    long exponent = (long) length - scale - 1;
    if (scale == 0) return sign + number;
    if (scale > 0 && exponent >= -6) return sign + plain(number, scale);
    int before = 1;
    if (thousands) {
      int rest = (int) Math.floorMod(exponent, 3L);
      exponent -= rest;
      before += rest;
      if (signum() == 0 && rest > 0) {
        exponent += 3;
        before = rest - 2;
        number = before == 0 ? "0.00" : "0.0";
        length = before = number.length();
      }
    }
    String body = before >= length ? number + "0".repeat(before - length)
        : number.substring(0, before) + "." + number.substring(before);
    return sign + body + (exponent == 0 ? "" : (exponent > 0 ? "E+" : "E") + exponent);
  }

  private static String plain(String number, int scale) {
    int point = number.length() - scale;
    if (point <= 0) return "0." + "0".repeat(-point) + number;
    return number.substring(0, point) + "." + number.substring(point);
  }

  @Override
  public String toString() {
    return text(false);
  }

  public String toEngineeringString() {
    return text(true);
  }

  public String toPlainString() {
    String number = digits.abs().toString(), sign = signum() < 0 ? "-" : "";
    if (scale > 0) return sign + plain(number, scale);
    return signum() == 0 ? "0" : sign + number + "0".repeat(-scale);
  }

  public BigInteger toBigInteger() {
    return setScale(0, RoundingMode.DOWN).digits;
  }

  public BigInteger toBigIntegerExact() {
    return setScale(0, RoundingMode.UNNECESSARY).digits;
  }

  public int intValue() {
    return toBigInteger().intValue();
  }

  public long longValue() {
    return toBigInteger().longValue();
  }

  public short shortValue() {
    return (short) intValue();
  }

  public byte byteValue() {
    return (byte) intValue();
  }

  public double doubleValue() {
    return Double.parseDouble(toString());
  }

  public float floatValue() {
    return Float.parseFloat(toString());
  }

  private BigInteger fits(int bits) {
    if ((long) precision() - scale > 19) throw new ArithmeticException("Overflow");
    BigInteger whole = toBigIntegerExact();
    if (whole.bitLength() >= bits) throw new ArithmeticException("Overflow");
    return whole;
  }

  public long longValueExact() {
    return fits(64).longValue();
  }

  public int intValueExact() {
    return fits(32).intValue();
  }

  public short shortValueExact() {
    return fits(16).shortValue();
  }

  public byte byteValueExact() {
    return fits(8).byteValue();
  }
}
