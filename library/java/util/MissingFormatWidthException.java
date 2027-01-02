package java.util;

public class MissingFormatWidthException extends IllegalFormatException {
  private final String $specifier;

  public MissingFormatWidthException(String specifier) {
    super(specifier);
    if (specifier == null) throw new NullPointerException();
    $specifier = specifier;
  }

  public String getFormatSpecifier() {
    return $specifier;
  }
}
