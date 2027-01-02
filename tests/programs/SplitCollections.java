import java.util.*;
import java.util.function.*;
public class SplitCollections {
  static <T> String show(Spliterator<T> s) {
    StringBuilder b = new StringBuilder();
    s.forEachRemaining(x -> b.append(x).append(' '));
    return b.toString();
  }
  static <T> void both(String n, Iterable<T> c) {
    Spliterator<T> s = c.spliterator();
    System.out.println(n + " " + s.estimateSize() + " " + s.characteristics() + " "
        + s.getExactSizeIfKnown());
    Spliterator<T> p = s.trySplit();
    System.out.println(
        (p == null ? "none"
                   : p.estimateSize() + " " + p.characteristics() + " " + show(p))
        + "| " + s.estimateSize() + " " + show(s));
  }
  static class Own implements Iterable<String> {
    public Iterator<String> iterator() {
      return List.of("x", "y", "z").iterator();
    }
  }
  public static void main(String[] a) {
    List<Integer> five = List.of(1, 2, 3, 4, 5);
    both("list.of", five);
    both("array", new ArrayList<>(five));
    both("linked", new LinkedList<>(five));
    both("aslist", Arrays.asList(3, 2));
    both("vector", new Vector<>(five));
    both("deque", new ArrayDeque<>(five));
    both("queue", new PriorityQueue<>(five));
    both("linkedset", new LinkedHashSet<>(five));
    both("own", new Own());
    Spliterator<Integer> t = new TreeSet<>(five).spliterator();
    System.out.println(t.characteristics() + " " + t.getComparator() + " "
        + t.hasCharacteristics(Spliterator.SORTED) + show(t));
    Spliterator<String> hs = new HashSet<>(List.of("a")).spliterator();
    System.out.println(hs.characteristics() + show(hs));
    Spliterator<String> u = Spliterators.spliteratorUnknownSize(
        List.of("p", "q").iterator(), Spliterator.ORDERED);
    System.out.println(u.estimateSize() + " " + u.characteristics()
        + u.tryAdvance(System.out::println)
        + u.tryAdvance(x -> System.out.println("!" + x)) + u.tryAdvance(x -> {}));
    Spliterator.OfInt n =
        Spliterators.spliterator(new int[] {4, 5, 6, 7}, Spliterator.ORDERED);
    Spliterator.OfInt half = n.trySplit();
    half.forEachRemaining((int x) -> System.out.print(x + " "));
    n.tryAdvance((IntConsumer) x -> System.out.print("one" + x));
    System.out.println(n.estimateSize());
    Spliterator.OfDouble d = Spliterators.spliterator(new double[] {1.5, 2}, 0);
    d.forEachRemaining((double x) -> System.out.print(x + " "));
    PrimitiveIterator.OfLong li =
        Spliterators.iterator(Spliterators.spliterator(new long[] {7, 8}, 0));
    System.out.println(li.nextLong() + li.next() + " " + li.hasNext());
    Spliterator<String> gen =
        new Spliterators.AbstractSpliterator<String>(3, Spliterator.SIZED) {
          int i; public boolean tryAdvance(Consumer<? super String> c) {
            if (i == 3)
              return false;
            c.accept("g" + i++);
            return true;
          }
        };
    System.out.println(gen.characteristics());
    Spliterator<String> gp = gen.trySplit();
    System.out.println(show(gp) + "/" + show(gen) + gen.estimateSize());
    try {
      new ArrayList<>(five).spliterator().getComparator();
    } catch (IllegalStateException e) {
      System.out.println("ise");
    }
    Iterator<Integer> it = Spliterators.iterator(five.spliterator());
    while (it.hasNext())
      System.out.print(it.next());
    System.out.println(Spliterators.emptySpliterator().estimateSize());
    System.out.println(show(Arrays.spliterator(new String[] {"s", "t"}))
        + Arrays.spliterator(new int[] {1, 2, 3}, 1, 3).estimateSize()
        + Arrays.spliterator(new String[] {"s"}).characteristics());
  }
}
