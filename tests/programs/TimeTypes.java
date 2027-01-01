import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
public class TimeTypes {
  LocalDate myLocalDate;
  static LocalDate keep(LocalDate value) {
    return value;
  }
  LocalTime myLocalTime;
  static LocalTime keep(LocalTime value) {
    return value;
  }
  LocalDateTime myLocalDateTime;
  static LocalDateTime keep(LocalDateTime value) {
    return value;
  }
  Instant myInstant;
  static Instant keep(Instant value) {
    return value;
  }
  Duration myDuration;
  static Duration keep(Duration value) {
    return value;
  }
  Period myPeriod;
  static Period keep(Period value) {
    return value;
  }
  ZoneId myZoneId;
  static ZoneId keep(ZoneId value) {
    return value;
  }
  ZoneOffset myZoneOffset;
  static ZoneOffset keep(ZoneOffset value) {
    return value;
  }
  ZonedDateTime myZonedDateTime;
  static ZonedDateTime keep(ZonedDateTime value) {
    return value;
  }
  OffsetDateTime myOffsetDateTime;
  static OffsetDateTime keep(OffsetDateTime value) {
    return value;
  }
  OffsetTime myOffsetTime;
  static OffsetTime keep(OffsetTime value) {
    return value;
  }
  Clock myClock;
  static Clock keep(Clock value) {
    return value;
  }
  Year myYear;
  static Year keep(Year value) {
    return value;
  }
  YearMonth myYearMonth;
  static YearMonth keep(YearMonth value) {
    return value;
  }
  MonthDay myMonthDay;
  static MonthDay keep(MonthDay value) {
    return value;
  }
  DayOfWeek myDayOfWeek;
  static DayOfWeek keep(DayOfWeek value) {
    return value;
  }
  Month myMonth;
  static Month keep(Month value) {
    return value;
  }
  DateTimeFormatter myDateTimeFormatter;
  static DateTimeFormatter keep(DateTimeFormatter value) {
    return value;
  }
  ChronoUnit myChronoUnit;
  static ChronoUnit keep(ChronoUnit value) {
    return value;
  }
  java.time.zone.ZoneRules myZoneRules;
  static java.time.zone.ZoneRules keep(java.time.zone.ZoneRules value) {
    return value;
  }
  public static void main(String[] args) {
    TimeTypes own = new TimeTypes();
    own.myZoneId = keep(ZoneId.of("UTC"));
    own.myMonth = keep(Month.MAY);
    own.myPeriod = keep(Period.ofDays(3));
    own.myYear = keep(Year.of(2024));
    System.out.println(own.myZoneId + " " + own.myMonth + " " + own.myPeriod + " "
        + own.myYear + " " + own.myClock);
    ChronoUnit unit = keep(ChronoUnit.DAYS);
    DayOfWeek day = keep(DayOfWeek.FRIDAY);
    DateTimeFormatter shown = keep(DateTimeFormatter.ISO_LOCAL_DATE);
    System.out.println(unit + " " + day + " " + shown.format(LocalDate.of(2024, 2, 29))
        + " " + keep(YearMonth.of(2024, 3)) + " " + keep(MonthDay.of(5, 6)) + " "
        + keep(ZoneOffset.ofHours(2)));
  }
}
