package java.nio.file.attribute;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

/** A time by its seconds since 1970 and the nanoseconds after them. */
public final class FileTime implements Comparable<FileTime> {
  private final double seconds;
  private final int nanos;

  private FileTime(double seconds, int nanos) {
    this.seconds = seconds;
    this.nanos = nanos;
  }

  /** The time of a status of the system. */
  public static FileTime at(double seconds, double nanos) {
    return new FileTime(seconds, (int) nanos);
  }

  private static double units(TimeUnit unit) {
    switch (unit) {
      case NANOSECONDS:
        return 1e9;
      case MICROSECONDS:
        return 1e6;
      case MILLISECONDS:
        return 1e3;
      case SECONDS:
        return 1;
      case MINUTES:
        return 1 / 60.0;
      case HOURS:
        return 1 / 3600.0;
      default:
        return 1 / 86400.0;
    }
  }

  public static FileTime from(long value, TimeUnit unit) {
    double units = units(unit);
    if (units < 1) return new FileTime((double) value * Math.round(1 / units), 0);
    long one = (long) units, seconds = Math.floorDiv(value, one);
    return new FileTime(seconds, (int) ((value - seconds * one) * (1000000000 / one)));
  }

  public static FileTime fromMillis(long value) {
    return from(value, TimeUnit.MILLISECONDS);
  }

  public static FileTime from(Instant instant) {
    return new FileTime(instant.getEpochSecond(), instant.getNano());
  }

  public long to(TimeUnit unit) {
    if (unit == null) throw new NullPointerException("unit");
    double units = units(unit);
    if (units < 1) return (long) Math.floor(seconds / Math.round(1 / units));
    long one = (long) units;
    return (long) seconds * one + nanos / (1000000000 / one);
  }

  public long toMillis() {
    return to(TimeUnit.MILLISECONDS);
  }

  public Instant toInstant() {
    return Instant.ofEpochSecond((long) seconds, nanos);
  }

  /** The parts that the system takes. */
  public double wholeSeconds() {
    return seconds;
  }

  public int partNanos() {
    return nanos;
  }

  public int compareTo(FileTime other) {
    return seconds != other.seconds ? (seconds < other.seconds ? -1 : 1) : Integer.compare(nanos, other.nanos);
  }

  public boolean equals(Object other) {
    return other instanceof FileTime && compareTo((FileTime) other) == 0;
  }

  public int hashCode() {
    return toInstant().hashCode();
  }

  private static void digits(StringBuilder text, int value, int size) {
    String digits = "" + value;
    for (int i = digits.length(); i < size; i++) text.append('0');
    text.append(digits);
  }

  public String toString() {
    double days = Math.floor(seconds / 86400);
    int second = (int) (seconds - days * 86400);
    /* The day of a year that begins in March, in a period of 400 years. */
    double since = days + 719468, period = Math.floor(since / 146097);
    int day = (int) (since - period * 146097);
    int year = (day - day / 1460 + day / 36524 - day / 146096) / 365;
    int rest = day - (365 * year + year / 4 - year / 100), month = (5 * rest + 2) / 153;
    double full = year + period * 400 + (month < 10 ? 0 : 1);
    StringBuilder text = new StringBuilder();
    if (full <= 0) text.append('-');
    digits(text, (int) (full <= 0 ? 1 - full : full), 4);
    text.append('-');
    digits(text, month < 10 ? month + 3 : month - 9, 2);
    text.append('-');
    digits(text, rest - (153 * month + 2) / 5 + 1, 2);
    text.append('T');
    digits(text, second / 3600, 2);
    text.append(':');
    digits(text, second / 60 % 60, 2);
    text.append(':');
    digits(text, second % 60, 2);
    if (nanos != 0) {
      text.append('.');
      digits(text, nanos, 9);
      while (text.charAt(text.length() - 1) == '0') text.setLength(text.length() - 1);
    }
    return text.append('Z').toString();
  }
}
