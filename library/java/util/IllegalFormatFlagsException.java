package java.util;

public class IllegalFormatFlagsException extends IllegalFormatException {
  private final String $flags;

  public IllegalFormatFlagsException(String flags) {
    super("Flags = '" + flags + "'");
    if (flags == null) throw new NullPointerException();
    $flags = flags;
  }

  public String getFlags() {
    return $flags;
  }
}
