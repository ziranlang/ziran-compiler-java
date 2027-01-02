package java.util;

public class FormatFlagsConversionMismatchException extends IllegalFormatException {
  private final String $flags;
  private final char $conversion;

  public FormatFlagsConversionMismatchException(String flags, char conversion) {
    super("Conversion = " + conversion + ", Flags = " + flags);
    if (flags == null) throw new NullPointerException();
    $flags = flags;
    $conversion = conversion;
  }

  public String getFlags() {
    return $flags;
  }

  public char getConversion() {
    return $conversion;
  }
}
