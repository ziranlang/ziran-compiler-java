package java.util;

import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** A value or none. */
public class Optional<T> {
  private final T value;

  private Optional(T value) {
    this.value = value;
  }

  public static <T> Optional<T> empty() {
    return new Optional<T>(null);
  }

  public static <T> Optional<T> of(T value) {
    return new Optional<T>(Objects.requireNonNull(value));
  }

  public static <T> Optional<T> ofNullable(T value) {
    return new Optional<T>(value);
  }

  public T get() {
    return orElseThrow();
  }

  public boolean isPresent() {
    return value != null;
  }

  public boolean isEmpty() {
    return value == null;
  }

  public void ifPresent(Consumer<T> action) {
    if (value != null) action.accept(value);
  }

  public void ifPresentOrElse(Consumer<T> action, Runnable other) {
    if (value != null) {
      action.accept(value);
    } else {
      other.run();
    }
  }

  public Optional<T> filter(Predicate<T> test) {
    return value == null || test.test(value) ? this : new Optional<T>(null);
  }

  public <U> Optional<U> map(Function<T, U> change) {
    return new Optional<U>(value == null ? null : change.apply(value));
  }

  public <U> Optional<U> flatMap(Function<T, Optional<U>> change) {
    return value == null ? new Optional<U>(null) : Objects.requireNonNull(change.apply(value));
  }

  public Optional<T> or(Supplier<Optional<T>> other) {
    return value != null ? this : Objects.requireNonNull(other.get());
  }

  public Stream<T> stream() {
    return value == null ? Stream.empty() : Stream.of(value);
  }

  public T orElse(T other) {
    return value != null ? value : other;
  }

  public T orElseGet(Supplier<T> other) {
    return value != null ? value : other.get();
  }

  public T orElseThrow() {
    if (value == null) throw new NoSuchElementException("No value present");
    return value;
  }

  public <X extends Throwable> T orElseThrow(Supplier<X> error) throws X {
    if (value == null) throw error.get();
    return value;
  }

  public boolean equals(Object other) {
    return other instanceof Optional && Objects.equals(value, ((Optional<T>) other).value);
  }

  public int hashCode() {
    return Objects.hashCode(value);
  }

  public String toString() {
    return value == null ? "Optional.empty" : "Optional[" + value + "]";
  }
}
