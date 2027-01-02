package java.util.concurrent;

import java.lang.Turn;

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

  /** A result that a long cannot hold becomes the largest or the smallest long. */
  public long convert(long amount, TimeUnit unit) {
    if (unit.nanoseconds < nanoseconds) return amount / (nanoseconds / unit.nanoseconds);
    long times = unit.nanoseconds / nanoseconds;
    double size = (double) amount * times;
    return size >= 9.223372036854775807E18 || size <= -9.223372036854775807E18 ? (long) size : amount * times;
  }

  /** The time after AMOUNT, for the waits of the scheduler. */
  double $end(long amount) {
    return Turn.after((double) amount * nanoseconds / 1000000.0);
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

  public void timedWait(Object monitor, long amount) throws InterruptedException {
    if (amount > 0) monitor.wait(toMillis(amount), (int) (toNanos(amount) % 1000000));
  }

  public void timedJoin(Thread thread, long amount) throws InterruptedException {
    if (amount > 0) thread.join(toMillis(amount), (int) (toNanos(amount) % 1000000));
  }

  public void sleep(long amount) throws InterruptedException {
    if (amount > 0) {
      Thread.sleep(toMillis(amount), (int) (toNanos(amount) % 1000000));
    }
  }
}
