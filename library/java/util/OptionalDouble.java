package java.util;

import java.util.NoSuchElementException;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;
import java.util.stream.DoubleStream;

/** A number or none. */
public class OptionalDouble {
  private final boolean present;
  private final double value;

  private OptionalDouble(boolean present, double value) {
    this.present = present;
    this.value = value;
  }

  public static OptionalDouble empty() {
    return new OptionalDouble(false, 0);
  }

  public static OptionalDouble of(double value) {
    return new OptionalDouble(true, value);
  }

  public double getAsDouble() {
    return orElseThrow();
  }

  public boolean isPresent() {
    return present;
  }

  public boolean isEmpty() {
    return !present;
  }

  public void ifPresent(DoubleConsumer action) {
    if (present) action.accept(value);
  }

  public void ifPresentOrElse(DoubleConsumer action, Runnable other) {
    if (present) {
      action.accept(value);
    } else {
      other.run();
    }
  }

  public DoubleStream stream() {
    return present ? DoubleStream.of(value) : DoubleStream.empty();
  }

  public double orElse(double other) {
    return present ? value : other;
  }

  public double orElseGet(DoubleSupplier other) {
    return present ? value : other.getAsDouble();
  }

  public double orElseThrow() {
    if (!present) throw new NoSuchElementException("No value present");
    return value;
  }

  public <X extends Throwable> double orElseThrow(Supplier<X> error) throws X {
    if (!present) throw error.get();
    return value;
  }

  public boolean equals(Object other) {
    return other instanceof OptionalDouble && present == ((OptionalDouble) other).present
        && Double.compare(value, ((OptionalDouble) other).value) == 0;
  }

  public int hashCode() {
    return present ? Double.hashCode(value) : 0;
  }

  public String toString() {
    return present ? "OptionalDouble[" + value + "]" : "OptionalDouble.empty";
  }
}
