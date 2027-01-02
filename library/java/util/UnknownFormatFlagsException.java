package java.util;

public class UnknownFormatFlagsException extends IllegalFormatException {
  private final String $flags;

  public UnknownFormatFlagsException(String flags) {
    super("Flags = " + flags);
    if (flags == null) throw new NullPointerException();
    $flags = flags;
  }

  public String getFlags() {
    return $flags;
  }
}
