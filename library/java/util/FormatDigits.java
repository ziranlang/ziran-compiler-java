package java.util;

/** A number that writes its own digits for a Formatter, which then need not know its class. */
public interface FormatDigits {
  /** The digits for a conversion, or null if it is not for this kind of number. */
  String $digits(int conversion, int places);
}
