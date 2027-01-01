package java.util;

import java.util.NoSuchElementException;
import java.util.function.LongConsumer;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.stream.LongStream;

/** A number or none. */
public class OptionalLong {
  private final boolean present;
  private final long value;

  private OptionalLong(boolean present, long value) {
    this.present = present;
    this.value = value;
  }

  public static OptionalLong empty() {
    return new OptionalLong(false, 0);
  }

  public static OptionalLong of(long value) {
    return new OptionalLong(true, value);
  }

  public long getAsLong() {
    return orElseThrow();
  }

  public boolean isPresent() {
    return present;
  }

  public boolean isEmpty() {
    return !present;
  }

  public void ifPresent(LongConsumer action) {
    if (present) action.accept(value);
  }

  public void ifPresentOrElse(LongConsumer action, Runnable other) {
    if (present) {
      action.accept(value);
    } else {
      other.run();
    }
  }

  public LongStream stream() {
    return present ? LongStream.of(value) : LongStream.empty();
  }

  public long orElse(long other) {
    return present ? value : other;
  }

  public long orElseGet(LongSupplier other) {
    return present ? value : other.getAsLong();
  }

  public long orElseThrow() {
    if (!present) throw new NoSuchElementException("No value present");
    return value;
  }

  public <X extends Throwable> long orElseThrow(Supplier<X> error) throws X {
    if (!present) throw error.get();
    return value;
  }

  public boolean equals(Object other) {
    return other instanceof OptionalLong && present == ((OptionalLong) other).present
        && Long.compare(value, ((OptionalLong) other).value) == 0;
  }

  public int hashCode() {
    return present ? Long.hashCode(value) : 0;
  }

  public String toString() {
    return present ? "OptionalLong[" + value + "]" : "OptionalLong.empty";
  }
}
