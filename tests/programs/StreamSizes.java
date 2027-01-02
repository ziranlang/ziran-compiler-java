import java.util.*;
import java.util.stream.*;
public class StreamSizes {
  static <T, S extends BaseStream<T, S>> int count(BaseStream<T, S> s) {
    int n = 0;
    Iterator<T> i = s.iterator();
    while (i.hasNext()) {
      i.next();
      n++;
    }
    s.close();
    return n;
  }
  public static void main(String[] a) {
    System.out.println(IntStream.of(1, 2, 3).spliterator().estimateSize() + " "
        + IntStream.range(0, 5).spliterator().characteristics() + " "
        + Stream.of("a", "b").spliterator().getExactSizeIfKnown() + " "
        + List.of(1, 2).stream().spliterator().estimateSize() + " "
        + Stream.of(1, 2).filter(x -> x > 1).spliterator().getExactSizeIfKnown());
    System.out.println(count(Stream.of("a", "b")) + " "
        + count(IntStream.range(0, 7).onClose(() -> System.out.println("closed"))) + " "
        + count(DoubleStream.of(1, 2)));
    BaseStream<Long, LongStream> b = LongStream.range(0, 3);
    System.out.println(
        b.isParallel() + " " + b.spliterator().tryAdvance(x -> System.out.println(x)));
  }
}
