package java.util;

public class UnknownFormatConversionException extends IllegalFormatException {
  private final String $conversion;

  public UnknownFormatConversionException(String conversion) {
    super("Conversion = '" + conversion + "'");
    if (conversion == null) throw new NullPointerException();
    $conversion = conversion;
  }

  public String getConversion() {
    return $conversion;
  }
}
