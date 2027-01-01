import java.time.*;
public class Zones {
  public static void main(String[] a) {
    Instant i = Instant.ofEpochMilli(1700000000123L);
    System.out.println(LocalDateTime.ofInstant(i, ZoneOffset.UTC));
    System.out.println(LocalDateTime.ofInstant(i, ZoneId.of("UTC")));
    System.out.println(LocalDateTime.ofInstant(i, ZoneId.systemDefault()));
    System.out.println(LocalDate.ofInstant(i, ZoneOffset.ofHours(3)) + " "
        + i.atZone(ZoneId.systemDefault()).toLocalDate());
  }
}
