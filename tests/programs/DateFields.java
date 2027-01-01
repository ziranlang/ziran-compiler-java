import java.util.*;

/** The fields of a Date, with values outside their range, and its statistics beside. */
public class DateFields {
  public static void main(String[] args) {
    Date date = new Date(124, 0, 31, 10, 20, 30);
    System.out.println(date.getYear() + " " + date.getMonth() + " " + date.getDate() + " " + date.getHours());
    date.setMonth(1);
    System.out.println(date.getMonth() + " " + date.getDate());
    date.setDate(0);
    System.out.println(date.getMonth() + " " + date.getDate());
    date.setHours(25);
    date.setMinutes(-1);
    date.setSeconds(61);
    System.out.println(date.getDate() + " " + date.getHours() + " " + date.getMinutes() + " " + date.getSeconds());
    date.setYear(99);
    System.out.println(new Date(99, 11, 31).before(new Date(100, 0, 1)) + " " + date.getYear());
    System.out.println(Date.UTC(70, 0, 2, 0, 0, 0) + " " + Date.UTC(100, 1, 29, 12, 0, 1) + " " + Date.UTC(69, 11, 31, 23, 59, 59));
    LongSummaryStatistics none = new LongSummaryStatistics();
    System.out.println(none.getMin() + " " + none.getMax() + " " + none.getAverage());
    none.accept(5);
    none.accept(-3);
    System.out.println(none);
    System.out.println(new IntSummaryStatistics(3, -2, 7, 11));
  }
}
