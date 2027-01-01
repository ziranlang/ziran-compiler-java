import java.util.*;
import java.util.function.*;
import java.util.concurrent.atomic.*;
/** Longs in lambdas and in the atomic classes. */
public class LongLambdas {
  interface Step { long next(long a, int b); }
  static long run(Step s) { return s.next(7, 2); }
  public static void main(String[] args) {
    LongUnaryOperator half = v -> v / 2;
    LongBinaryOperator sum = (long a, long b) -> a + b;
    LongPredicate odd = v -> v % 2 == 1;
    LongFunction<String> text = v -> "<" + v / 3 + ">";
    ToLongFunction<String> size = s -> s.length() / 2;
    LongSupplier five = () -> 11 / 2;
    LongToIntFunction low = v -> (int) (v / 4);
    LongConsumer say = v -> System.out.println(v / 2);
    System.out.println(half.applyAsLong(7) + " " + sum.applyAsLong(3, 4) + " " + odd.test(9) + " " + text.apply(10L) + " " + size.applyAsLong("abcde") + " " + five.getAsLong() + " " + low.applyAsInt(11) + " " + run((a, b) -> a / b) + " " + half.andThen(half).applyAsLong(20));
    say.accept(9);
    AtomicLong at = new AtomicLong(7);
    AtomicInteger ai = new AtomicInteger(Integer.MAX_VALUE);
    AtomicReference<String> ar = new AtomicReference<>("a");
    AtomicBoolean ab = new AtomicBoolean();
    LongAdder la = new LongAdder();
    AtomicIntegerArray ia = new AtomicIntegerArray(3);
    AtomicReferenceArray<String> ra = new AtomicReferenceArray<>(2);
    AtomicStampedReference<String> sr = new AtomicStampedReference<>("s", 1);
    LongAccumulator lc = new LongAccumulator(Long::max, 3);
    la.add(5); la.increment(); ia.addAndGet(1, 4); ra.set(1, "z"); lc.accumulate(9); int[] h = {0};
    System.out.println(at.updateAndGet(v -> v / 2) + " " + at.getAndAccumulate(5, (p, q) -> p * q) + " " + at + " " + ai.incrementAndGet() + " " + ar.updateAndGet(s -> s + "b") + " " + ar.compareAndSet("x", "y") + " " + ab.getAndSet(true) + ab.get() + " " + la.sum() + " " + ia + " " + ra + " " + sr.compareAndSet("s", "t", 1, 2) + sr.get(h) + h[0] + " " + lc.get() + " " + ai.get() / 2);
    try { ia.get(3); } catch (IndexOutOfBoundsException e) { System.out.println(e.getMessage()); }
  }
}
