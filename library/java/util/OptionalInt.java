package java.util;

import java.util.NoSuchElementException;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.stream.IntStream;

/** A number or none. */
public class OptionalInt {
  private final boolean present;
  private final int value;

  private OptionalInt(boolean present, int value) {
    this.present = present;
    this.value = value;
  }

  public static OptionalInt empty() {
    return new OptionalInt(false, 0);
  }

  public static OptionalInt of(int value) {
    return new OptionalInt(true, value);
  }

  public int getAsInt() {
    return orElseThrow();
  }

  public boolean isPresent() {
    return present;
  }

  public boolean isEmpty() {
    return !present;
  }

  public void ifPresent(IntConsumer action) {
    if (present) action.accept(value);
  }

  public void ifPresentOrElse(IntConsumer action, Runnable other) {
    if (present) {
      action.accept(value);
    } else {
      other.run();
    }
  }

  public IntStream stream() {
    return present ? IntStream.of(value) : IntStream.empty();
  }

  public int orElse(int other) {
    return present ? value : other;
  }

  public int orElseGet(IntSupplier other) {
    return present ? value : other.getAsInt();
  }

  public int orElseThrow() {
    if (!present) throw new NoSuchElementException("No value present");
    return value;
  }

  public <X extends Throwable> int orElseThrow(Supplier<X> error) throws X {
    if (!present) throw error.get();
    return value;
  }

  public boolean equals(Object other) {
    return other instanceof OptionalInt && present == ((OptionalInt) other).present
        && Integer.compare(value, ((OptionalInt) other).value) == 0;
  }

  public int hashCode() {
    return present ? Integer.hashCode(value) : 0;
  }

  public String toString() {
    return present ? "OptionalInt[" + value + "]" : "OptionalInt.empty";
  }
}
