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
