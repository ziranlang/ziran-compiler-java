import java.util.*;
import java.util.function.*;
import java.util.stream.*;
public class StreamSources {
  static class Own implements Iterable<String> {
    public Iterator<String> iterator() {
      return List.of("x", "y", "z").iterator();
    }
  }
  public static void main(String[] a) {
    System.out.println(StreamSupport.stream(new Own().spliterator(), false)
            .map(String::toUpperCase)
            .collect(Collectors.toList()));
    Iterable<Integer> it = () -> Stream.iterate(1, x -> x * 2).limit(5).iterator();
    System.out.println(
        StreamSupport.stream(it.spliterator(), false).mapToInt(x -> x).sum());
    PrimitiveIterator.OfInt p = IntStream.range(0, 4).iterator();
    int s = 0;
    while (p.hasNext())
      s += p.nextInt();
    System.out.println(s);
    PrimitiveIterator.OfDouble d = DoubleStream.of(1.5, 2.5).iterator();
    System.out.println(d.nextDouble() + d.next());
    Spliterator.OfInt sp = IntStream.rangeClosed(1, 3).spliterator();
    sp.forEachRemaining((int x) -> System.out.print(x));
    System.out.println();
    Spliterator<String> t = Stream.of("a", "b").spliterator();
    t.tryAdvance(System.out::print);
    t.tryAdvance(System.out::println);
    System.out.println(
        StreamSupport.intStream(Spliterators.spliterator(new int[] {3, 4}, 0), false)
            .boxed()
            .collect(Collectors.toList())
        + " "
        + StreamSupport
            .stream(Spliterators.spliteratorUnknownSize(
                        List.of(1, 2).iterator(), Spliterator.ORDERED),
                false)
            .count());
  }
}
