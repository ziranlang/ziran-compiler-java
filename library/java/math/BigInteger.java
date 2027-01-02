package java.math;

import java.util.FormatDigits;
import java.util.Random;

/** A whole number of any size. */
public class BigInteger implements Comparable<BigInteger>, FormatDigits {
  public static final BigInteger ZERO = BigInteger.valueOf(0);
  public static final BigInteger ONE = BigInteger.valueOf(1);
  public static final BigInteger TWO = BigInteger.valueOf(2);
  public static final BigInteger TEN = BigInteger.valueOf(10);

  /** How many digits of each radix an int can hold. */
  private static final int[] GROUP = {
    0, 0, 30, 19, 15, 13, 11, 11, 10, 9, 9, 8, 8, 8, 8, 7, 7, 7, 7, 7, 7, 7, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6,
    5
  };

  private static final int[] PRIMES = {2, 3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37, 41, 43, 47, 53};

  /** The integer of the engine. */
  private final Object $value;

  /** Wraps an integer of the engine. The second word only tells this from the others. */
  private BigInteger(Object value, boolean own) {
    $value = value;
  }

  public BigInteger(String text) {
    this(text, 10);
  }

  public BigInteger(String text, int radix) {
    int length = text.length(), at = 0;
    if (radix < Character.MIN_RADIX || radix > Character.MAX_RADIX) {
      throw new NumberFormatException("Radix out of range");
    }
    int minus = text.lastIndexOf('-'), plus = text.lastIndexOf('+');
    if (minus >= 0 || plus >= 0) {
      if (minus + plus != -1) throw new NumberFormatException("Illegal embedded sign character");
      at = 1;
    }
    if (at == length) throw new NumberFormatException("Zero length BigInteger");
    while (at < length - 1 && Character.digit(text.charAt(at), radix) == 0) at++;
    int group = GROUP[radix], end = at + (length - at) % group;
    if (end == at) end += group;
    Object value = integerOf(0), scale = integerOf((long) Math.pow(radix, group));
    for (; at < length; at = end, end += group) {
      int part;
      try {
        part = Integer.parseInt(text.substring(at, end), radix);
      } catch (NumberFormatException e) {
        part = -1;
      }
      if (part < 0) {
        throw new NumberFormatException("For input string: \"" + text.substring(at, end) + "\""
            + (radix == 10 ? "" : " under radix " + radix));
      }
      value = integerPlus(integerTimes(value, scale), integerOf(part));
    }
    $value = minus == 0 ? integerMinus(integerOf(0), value) : value;
  }

  /** The number in two's complement, highest byte first. */
  public BigInteger(byte[] bytes) {
    this(bytes, 0, bytes.length);
  }

  public BigInteger(byte[] bytes, int from, int length) {
    if (bytes.length == 0) throw new NumberFormatException("Zero length BigInteger");
    Object value = magnitude(bytes, from, length);
    $value = length > 0 && bytes[from] < 0
        ? integerMinus(value, integerShift(integerOf(1), 8.0 * length)) : value;
  }

  public BigInteger(int sign, byte[] bytes) {
    this(sign, bytes, 0, bytes.length);
  }

  public BigInteger(int sign, byte[] bytes, int from, int length) {
    if (sign < -1 || sign > 1) throw new NumberFormatException("Invalid signum value");
    Object value = magnitude(bytes, from, length), zero = integerOf(0);
    if (sign == 0 && integerLess(zero, value)) throw new NumberFormatException("signum-magnitude mismatch");
    $value = sign < 0 ? integerMinus(zero, value) : value;
  }

  /** A number with BITS random bits. */
  public BigInteger(int bits, Random random) {
    if (bits < 0) throw new IllegalArgumentException("numBits must be non-negative");
    byte[] bytes = new byte[(bits >> 3) + ((bits & 7) == 0 ? 0 : 1)];
    if (bytes.length > 0) {
      random.nextBytes(bytes);
      bytes[0] = (byte) (bytes[0] & (255 >> (8 * bytes.length - bits)));
    }
    $value = magnitude(bytes, 0, bytes.length);
  }

  private static native Object integerOf(long value);

  private static native Object integerPlus(Object a, Object b);

  private static native Object integerMinus(Object a, Object b);

  private static native Object integerTimes(Object a, Object b);

  private static native Object integerOver(Object a, Object b);

  private static native Object integerRest(Object a, Object b);

  private static native Object integerPower(Object a, double exponent);

  private static native Object integerAnd(Object a, Object b);

  private static native Object integerOr(Object a, Object b);

  private static native Object integerXor(Object a, Object b);

  /** Shifts to the left, or to the right when PLACES is negative. */
  private static native Object integerShift(Object a, double places);

  private static native boolean integerLess(Object a, Object b);

  private static native boolean integerSame(Object a, Object b);

  private static native int integerSign(Object a);

  private static native String integerText(Object a, int radix);

  /** The 32 bits that start at bit 32 times INDEX. */
  private static native int integerWord(Object a, double index);

  private static native long integerLong(Object a);

  private static native double integerDouble(Object a);

  private static Object magnitude(byte[] bytes, int from, int length) {
    if (from < 0 || length < 0 || from > bytes.length - length) {
      throw new IndexOutOfBoundsException(
          "Range [" + from + ", " + from + " + " + length + ") out of bounds for length " + bytes.length);
    }
    Object value = integerOf(0);
    for (int i = from; i < from + length; i++) {
      value = integerPlus(integerShift(value, 8), integerOf(bytes[i] & 255));
    }
    return value;
  }

  private static BigInteger of(Object value) {
    return new BigInteger(value, true);
  }

  public static BigInteger valueOf(long value) {
    return of(integerOf(value));
  }

  /** The same as the constructor, for the frontend's own code. */
  public static BigInteger $of(String text) {
    return new BigInteger(text);
  }

  /** The digits for a conversion of String.format, or null when it is not for whole numbers. */
  public String $digits(int conversion, int places) {
    return conversion == 'd' ? toString() : conversion == 'x' ? toString(16) : conversion == 'o' ? toString(8) : null;
  }

  private static ArithmeticException noDivision() {
    return new ArithmeticException("BigInteger divide by zero");
  }

  public BigInteger add(BigInteger other) {
    return of(integerPlus($value, other.$value));
  }

  public BigInteger subtract(BigInteger other) {
    return of(integerMinus($value, other.$value));
  }

  public BigInteger multiply(BigInteger other) {
    return of(integerTimes($value, other.$value));
  }

  public BigInteger parallelMultiply(BigInteger other) {
    return multiply(other);
  }

  public BigInteger divide(BigInteger other) {
    if (other.signum() == 0) throw noDivision();
    return of(integerOver($value, other.$value));
  }

  public BigInteger remainder(BigInteger other) {
    if (other.signum() == 0) throw noDivision();
    return of(integerRest($value, other.$value));
  }

  public BigInteger[] divideAndRemainder(BigInteger other) {
    BigInteger whole = divide(other);
    return new BigInteger[] {whole, subtract(whole.multiply(other))};
  }

  public BigInteger mod(BigInteger modulus) {
    if (modulus.signum() <= 0) throw new ArithmeticException("BigInteger: modulus not positive");
    BigInteger rest = remainder(modulus);
    return rest.signum() < 0 ? rest.add(modulus) : rest;
  }

  public BigInteger pow(int exponent) {
    if (exponent < 0) throw new ArithmeticException("Negative exponent");
    return of(integerPower($value, exponent));
  }

  public BigInteger gcd(BigInteger other) {
    BigInteger a = abs(), b = other.abs();
    while (b.signum() != 0) {
      BigInteger rest = a.remainder(b);
      a = b;
      b = rest;
    }
    return a;
  }

  public BigInteger modInverse(BigInteger modulus) {
    if (modulus.signum() <= 0) throw new ArithmeticException("BigInteger: modulus not positive");
    BigInteger a = mod(modulus), b = modulus, now = ONE, next = ZERO;
    while (b.signum() != 0) {
      BigInteger[] parts = a.divideAndRemainder(b);
      BigInteger after = now.subtract(parts[0].multiply(next));
      a = b;
      b = parts[1];
      now = next;
      next = after;
    }
    if (!a.equals(ONE)) throw new ArithmeticException("BigInteger not invertible.");
    return now.mod(modulus);
  }

  public BigInteger modPow(BigInteger exponent, BigInteger modulus) {
    if (modulus.signum() <= 0) throw new ArithmeticException("BigInteger: modulus not positive");
    BigInteger square = exponent.signum() < 0 ? modInverse(modulus) : mod(modulus), result = ONE.mod(modulus);
    BigInteger left = exponent.abs();
    for (int i = 0, bits = left.bitLength(); i < bits; i++) {
      if (left.testBit(i)) result = result.multiply(square).remainder(modulus);
      if (i + 1 < bits) square = square.multiply(square).remainder(modulus);
    }
    return result;
  }

  public BigInteger sqrt() {
    if (signum() < 0) throw new ArithmeticException("Negative BigInteger");
    if (signum() == 0) return ZERO;
    BigInteger root = ONE.shiftLeft((bitLength() + 1) / 2);
    while (true) {
      BigInteger next = root.add(divide(root)).shiftRight(1);
      if (next.compareTo(root) >= 0) return root;
      root = next;
    }
  }

  public BigInteger[] sqrtAndRemainder() {
    BigInteger root = sqrt();
    return new BigInteger[] {root, subtract(root.multiply(root))};
  }

  public BigInteger abs() {
    return signum() < 0 ? negate() : this;
  }

  public BigInteger negate() {
    return of(integerMinus(integerOf(0), $value));
  }

  public int signum() {
    return integerSign($value);
  }

  public BigInteger and(BigInteger other) {
    return of(integerAnd($value, other.$value));
  }

  public BigInteger or(BigInteger other) {
    return of(integerOr($value, other.$value));
  }

  public BigInteger xor(BigInteger other) {
    return of(integerXor($value, other.$value));
  }

  public BigInteger not() {
    return of(integerMinus(integerOf(-1), $value));
  }

  public BigInteger andNot(BigInteger other) {
    return and(other.not());
  }

  public BigInteger shiftLeft(int places) {
    return of(integerShift($value, places));
  }

  public BigInteger shiftRight(int places) {
    return of(integerShift($value, -(double) places));
  }

  private static BigInteger bit(int index) {
    if (index < 0) throw new ArithmeticException("Negative bit address");
    return ONE.shiftLeft(index);
  }

  public boolean testBit(int index) {
    if (index < 0) throw new ArithmeticException("Negative bit address");
    return (integerWord($value, index >> 5) >> (index & 31) & 1) != 0;
  }

  public BigInteger setBit(int index) {
    return or(bit(index));
  }

  public BigInteger clearBit(int index) {
    return andNot(bit(index));
  }

  public BigInteger flipBit(int index) {
    return xor(bit(index));
  }

  public int getLowestSetBit() {
    if (signum() == 0) return -1;
    int index = 0, word;
    while ((word = integerWord($value, index)) == 0) index++;
    return 32 * index + Integer.numberOfTrailingZeros(word);
  }

  /** How many bits the number has without its sign. */
  public int bitLength() {
    Object value = signum() < 0 ? not().$value : $value;
    int digits = integerText(value, 16).length() - 1;
    return 4 * digits + 32 - Integer.numberOfLeadingZeros(
        integerWord(integerShift(value, -4.0 * digits), 0));
  }

  /** How many bits differ from the sign. */
  public int bitCount() {
    Object value = signum() < 0 ? not().$value : $value;
    int count = 0;
    for (int i = (bitLength() - 1) >> 5; i >= 0; i--) count += Integer.bitCount(integerWord(value, i));
    return count;
  }

  /** Whether the number is prime. Below 3 * 10^24 this is certain. */
  public boolean isProbablePrime(int certainty) {
    if (certainty <= 0) return true;
    BigInteger value = abs();
    if (value.compareTo(TWO) < 0) return false;
    for (int prime : PRIMES) {
      BigInteger small = valueOf(prime);
      if (value.equals(small)) return true;
      if (value.remainder(small).signum() == 0) return false;
    }
    BigInteger less = value.subtract(ONE);
    int twos = less.getLowestSetBit();
    BigInteger odd = less.shiftRight(twos);
    for (int prime : PRIMES) {
      BigInteger power = valueOf(prime).modPow(odd, value);
      boolean passes = power.equals(ONE) || power.equals(less);
      for (int i = 1; i < twos && !passes; i++) {
        power = power.multiply(power).remainder(value);
        passes = power.equals(less);
      }
      if (!passes) return false;
    }
    return true;
  }

  public BigInteger nextProbablePrime() {
    if (signum() < 0) throw new ArithmeticException("start < 0: " + this);
    if (compareTo(ONE) <= 0) return TWO;
    BigInteger next = add(testBit(0) ? TWO : ONE);
    while (!next.isProbablePrime(100)) next = next.add(TWO);
    return next;
  }

  public int compareTo(BigInteger other) {
    return integerLess($value, other.$value) ? -1 : integerLess(other.$value, $value) ? 1 : 0;
  }

  public BigInteger min(BigInteger other) {
    return compareTo(other) < 0 ? this : other;
  }

  public BigInteger max(BigInteger other) {
    return compareTo(other) > 0 ? this : other;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof BigInteger && integerSame($value, ((BigInteger) other).$value);
  }

  @Override
  public int hashCode() {
    Object value = abs().$value;
    int hash = 0;
    for (int i = (bitLength() + 31) >> 5; i >= 0; i--) hash = 31 * hash + integerWord(value, i);
    return hash * signum();
  }

  @Override
  public String toString() {
    return integerText($value, 10);
  }

  public String toString(int radix) {
    return integerText($value, radix < Character.MIN_RADIX || radix > Character.MAX_RADIX ? 10 : radix);
  }

  public byte[] toByteArray() {
    byte[] bytes = new byte[bitLength() / 8 + 1];
    for (int i = 0; i < bytes.length; i++) {
      bytes[bytes.length - 1 - i] = (byte) (integerWord($value, i >> 2) >> 8 * (i & 3));
    }
    return bytes;
  }

  public int intValue() {
    return integerWord($value, 0);
  }

  public long longValue() {
    return integerLong($value);
  }

  public short shortValue() {
    return (short) intValue();
  }

  public byte byteValue() {
    return (byte) intValue();
  }

  public double doubleValue() {
    return integerDouble($value);
  }

  public float floatValue() {
    return Float.parseFloat(toString());
  }

  private void fits(int bits, String type) {
    if (bitLength() >= bits) throw new ArithmeticException("BigInteger out of " + type + " range");
  }

  public long longValueExact() {
    fits(64, "long");
    return longValue();
  }

  public int intValueExact() {
    fits(32, "int");
    return intValue();
  }

  public short shortValueExact() {
    fits(16, "short");
    return shortValue();
  }

  public byte byteValueExact() {
    fits(8, "byte");
    return byteValue();
  }
}
