package java.util;

/** A moment in milliseconds since 1970. The fields and the text are in the local time zone. */
public class Date implements Comparable<Date> {
  private static final String DAYS = "SunMonTueWedThuFriSat";
  private static final String MONTHS = "JanFebMarAprMayJunJulAugSepOctNovDec";

  private long $time;

  public Date() {
    this(System.currentTimeMillis());
  }

  public Date(long time) {
    $time = time;
  }

  public Date(int year, int month, int date) {
    this(year, month, date, 0, 0, 0);
  }

  public Date(int year, int month, int date, int hours, int minutes) {
    this(year, month, date, hours, minutes, 0);
  }

  public Date(int year, int month, int date, int hours, int minutes, int seconds) {
    set(year + 1900, month, date, hours, minutes, seconds, 0);
  }

  /** Days since 1970 of a date whose month and day may lie outside their range. */
  private static double days(int year, int month, int date) {
    int months = month + 10, years = year + Math.floorDiv(months, 12) - 1;
    int era = Math.floorDiv(years, 400), rest = years - era * 400;
    int inYear = (153 * Math.floorMod(months, 12) + 2) / 5;
    return era * 146097.0 + rest * 365 + rest / 4 - rest / 100 + inYear + date - 719469;
  }

  /** The moment of a local time. A time that a clock change skips is later by the change. */
  private void set(int year, int month, int date, int hours, int minutes, int seconds, double rest) {
    double local = days(year, month, date) * 86400 + hours * 3600.0 + minutes * 60.0 + seconds;
    double before = offset((local - 86400) * 1000), after = offset((local + 86400) * 1000);
    double moment = local - before;
    if (offset(moment * 1000) != before && offset((local - after) * 1000) == after) moment = local - after;
    $time = (long) (moment * 1000 + rest);
  }

  private void change(int field, int value) {
    int[] date = civil();
    int[] parts = {date[0], date[1], date[2], getHours(), getMinutes(), getSeconds()};
    parts[field] = value;
    set(parts[0], parts[1], parts[2], parts[3], parts[4], parts[5], Math.floorMod($time, 1000));
  }

  public void setYear(int year) {
    change(0, year + 1900);
  }

  public void setMonth(int month) {
    change(1, month);
  }

  public void setDate(int date) {
    change(2, date);
  }

  public void setHours(int hours) {
    change(3, hours);
  }

  public void setMinutes(int minutes) {
    change(4, minutes);
  }

  public void setSeconds(int seconds) {
    change(5, seconds);
  }

  public static long UTC(int year, int month, int date, int hours, int minutes, int seconds) {
    return (long) ((days(year + 1900, month, date) * 86400 + hours * 3600.0 + minutes * 60.0 + seconds) * 1000);
  }

  private static native double offset(double time);

  private static native String zone(double time);

  public long getTime() {
    return $time;
  }

  public void setTime(long time) {
    $time = time;
  }

  public boolean before(Date other) {
    return $time < other.$time;
  }

  public boolean after(Date other) {
    return $time > other.$time;
  }

  @Override
  public int compareTo(Date other) {
    return $time < other.$time ? -1 : $time > other.$time ? 1 : 0;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof Date && ((Date) other).$time == $time;
  }

  @Override
  public int hashCode() {
    return Long.hashCode($time);
  }

  /** Local time as seconds since 1970. */
  private double local() {
    return Math.floor($time / 1000.0) + offset($time);
  }

  /** The year, the month from 0 and the day of the month. */
  private int[] civil() {
    int day = (int) Math.floor(local() / 86400) + 719468;
    int era = Math.floorDiv(day, 146097);
    int rest = day - era * 146097;
    int year = (rest - rest / 1460 + rest / 36524 - rest / 146096) / 365;
    int inYear = rest - (365 * year + year / 4 - year / 100);
    int month = (5 * inYear + 2) / 153;
    int date = inYear - (153 * month + 2) / 5 + 1;
    return new int[] {year + era * 400 + (month > 9 ? 1 : 0), (month + 2) % 12, date};
  }

  private int second() {
    return (int) (local() - Math.floor(local() / 86400) * 86400);
  }

  public int getYear() {
    return civil()[0] - 1900;
  }

  public int getMonth() {
    return civil()[1];
  }

  public int getDate() {
    return civil()[2];
  }

  public int getDay() {
    return Math.floorMod((int) Math.floor(local() / 86400) + 4, 7);
  }

  public int getHours() {
    return second() / 3600;
  }

  public int getMinutes() {
    return second() / 60 % 60;
  }

  public int getSeconds() {
    return second() % 60;
  }

  /** The minutes that UTC is ahead of the local time. */
  public int getTimezoneOffset() {
    return (int) (-offset($time) / 60);
  }

  @Override
  public Object clone() {
    return new Date($time);
  }

  private static String two(int number) {
    return number < 10 ? "0" + number : "" + number;
  }

  @Override
  public String toString() {
    int[] date = civil();
    int day = getDay() * 3, month = date[1] * 3;
    return DAYS.substring(day, day + 3)
        + " "
        + MONTHS.substring(month, month + 3)
        + " "
        + two(date[2])
        + " "
        + two(getHours())
        + ":"
        + two(getMinutes())
        + ":"
        + two(getSeconds())
        + " "
        + zone($time)
        + " "
        + date[0];
  }
}
