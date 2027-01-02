import java.util.*;
import java.util.stream.*;
public class LongShifts {
  public static void main(String[] a) {
    System.out.println(
        Stream.iterate(1L, x -> x + 1).limit(20).reduce(1L, (x, y) -> x * y));
    List<Long> l = new ArrayList<>(List.of(5L, 7L));
    System.out.println(l.get(0) * l.get(1));
  }
}
