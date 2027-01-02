package java.util;

public class MissingResourceException extends RuntimeException {
  private final String $class;
  private final String $key;

  public MissingResourceException(String message, String className, String key) {
    super(message);
    $class = className;
    $key = key;
  }

  public String getClassName() {
    return $class;
  }

  public String getKey() {
    return $key;
  }
}
