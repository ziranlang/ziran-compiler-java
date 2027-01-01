package java.util.concurrent;

/** Units of time, which convert without rounding up and sleep. */
public enum TimeUnit {
  NANOSECONDS(1),
  MICROSECONDS(1000),
  MILLISECONDS(1000000),
  SECONDS(1000000000L),
  MINUTES(60000000000L),
  HOURS(3600000000000L),
  DAYS(86400000000000L);

  private final long nanoseconds;

  TimeUnit(long nanoseconds) {
    this.nanoseconds = nanoseconds;
  }

  public long convert(long amount, TimeUnit unit) {
    return unit.nanoseconds >= nanoseconds
        ? amount * (unit.nanoseconds / nanoseconds)
        : amount / (nanoseconds / unit.nanoseconds);
  }

  public long toNanos(long amount) {
    return NANOSECONDS.convert(amount, this);
  }

  public long toMicros(long amount) {
    return MICROSECONDS.convert(amount, this);
  }

  public long toMillis(long amount) {
    return MILLISECONDS.convert(amount, this);
  }

  public long toSeconds(long amount) {
    return SECONDS.convert(amount, this);
  }

  public long toMinutes(long amount) {
    return MINUTES.convert(amount, this);
  }

  public long toHours(long amount) {
    return HOURS.convert(amount, this);
  }

  public long toDays(long amount) {
    return DAYS.convert(amount, this);
  }

  public void sleep(long amount) throws InterruptedException {
    if (amount > 0) {
      Thread.sleep(toMillis(amount), (int) (toNanos(amount) % 1000000));
    }
  }
}
