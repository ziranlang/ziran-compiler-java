package java.util;

public class IllegalFormatConversionException extends IllegalFormatException {
  private final char $conversion;
  private final Class<?> $kind;

  public IllegalFormatConversionException(char conversion, Class<?> kind) {
    super(conversion + " != " + kind.getName());
    if (kind == null) throw new NullPointerException();
    $conversion = conversion;
    $kind = kind;
  }

  public char getConversion() {
    return $conversion;
  }

  public Class<?> getArgumentClass() {
    return $kind;
  }
}
