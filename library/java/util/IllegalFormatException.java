package java.util;

/** A pattern that does not fit its arguments, or is none. */
public class IllegalFormatException extends IllegalArgumentException {
  IllegalFormatException(String message) {
    super(message);
  }
}
