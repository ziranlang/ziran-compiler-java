import java.time.*;
import java.util.*;
/** Fields, parameters and collections of dates, times and bit sets. */
public class DateTypes {
  LocalDate born = LocalDate.of(1990, 5, 17);
  static LocalDate next(LocalDate day) { return day.plusDays(1); }
  static long hours(Duration d) { return d.toHours(); }
  public static void main(String[] args) {
    LocalDate day = LocalDate.of(2024, 2, 28);
    System.out.println(next(day) + " " + next(next(day)) + " " + day.getDayOfWeek() + " " + day.isLeapYear() + " " + new DateTypes().born.getYear());
    LocalDateTime at = LocalDateTime.of(2024, 1, 2, 3, 4, 5);
    System.out.println(at + " " + at.plusHours(30).toLocalDate() + " " + at.getMinute());
    LocalTime time = LocalTime.of(23, 30);
    System.out.println(time.plusMinutes(45) + " " + time.isAfter(LocalTime.NOON));
    Duration d = Duration.ofMinutes(150);
    System.out.println(d + " " + hours(d) + " " + d.plus(Duration.ofSeconds(5)).getSeconds());
    List<LocalDate> days = new ArrayList<>();
    days.add(day);
    days.add(LocalDate.of(2023, 12, 31));
    for (LocalDate x : days) System.out.println(x.getMonthValue() + " " + x.lengthOfMonth());
    Collections.sort(days, (a, b) -> a.compareTo(b));
    System.out.println(days + " " + days.get(0).equals(LocalDate.of(2023, 12, 31)) + " " + days.contains(day));
    Map<String, LocalDate> plan = new TreeMap<>();
    plan.put("end", day.plusMonths(3));
    System.out.println(plan + " " + plan.get("end").getDayOfMonth());
    LocalDate none = null;
    System.out.println(none == null ? "none" : none.toString());
    Instant start = Instant.ofEpochSecond(86400);
    System.out.println(start + " " + start.toEpochMilli());
    BitSet bits = new BitSet();
    bits.set(3);
    bits.set(5, 8);
    System.out.println(bits + " " + bits.cardinality() + " " + bits.nextClearBit(5) + " " + bits.get(4));
    BitSet other = BitSet.valueOf(new long[] {40});
    other.and(bits);
    System.out.println(other + " " + other.stream().sum());
  }
}
