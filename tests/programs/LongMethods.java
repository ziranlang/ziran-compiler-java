import java.util.*;
import java.util.concurrent.atomic.*;
/** The methods of Long and Math with values that no double holds. */
public class LongMethods {
  static long total; long[] kept = {1, Long.MAX_VALUE, 3}; static final long MASK = 0xFFFFFFFFFFFFL;
  static long fib(int n) { long a = 0, b = 1; for (int i = 0; i < n; i++) { long t = a + b; a = b; b = t; } return a; }
  static int mix(long z) { z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L; z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL; return (int) (z ^ (z >>> 31)); }
  static void over(long x) { System.out.println("long " + x); }
  static void over(double x) { System.out.println("double " + x); }
  static void over(Object x) { System.out.println("object " + x); }
  public static void main(String[] args) {
    System.out.println(fib(92) + " " + fib(93) + " " + mix(1) + " " + mix(-77));
    long x = Long.MAX_VALUE;
    double d = x;
    float f = x;
    int i = (int) x;
    byte b = (byte) (x >> 3);
    char c = (char) x;
    short s = (short) (x - 5);
    System.out.println(d + " " + f + " " + i + " " + b + " " + (int) c + " " + s + " " + (x == d) + " " + (x > 1.5) + " " + (x * 0.5) + " " + (1f / x) + " " + (x + 0.5f));
    x += 2;
    System.out.println(x);
    x -= 3;
    System.out.println(x);
    x *= 7;
    System.out.println(x);
    x /= 3;
    System.out.println(x);
    x %= 1000;
    System.out.println(x);
    x <<= 61;
    System.out.println(x);
    x >>= 2;
    System.out.println(x);
    x >>>= 1;
    System.out.println(x);
    x ^= -1L;
    System.out.println(x);
    x |= 5;
    x &= MASK;
    System.out.println(x);
    i = 5;
    i += Long.MAX_VALUE;
    System.out.println(i);
    i -= 3000000000L;
    System.out.println(i);
    d = 1;
    d += Long.MIN_VALUE;
    System.out.println(d);
    x = 10;
    x *= 2.55;
    System.out.println(x);
    x += 1e19;
    System.out.println(x);
    f = 2;
    f *= Long.MAX_VALUE;
    System.out.println(f);
    x = Long.MIN_VALUE;
    System.out.println(-x + " " + ~x + " " + +x + " " + (x - 1) + " " + Math.abs(x) + " " + (x / -1) + " " + (x % -1) + " " + -5L + " " + ~5L + " " + -(5L) + " " + (- 9223372036854775807L));
    x = Long.MAX_VALUE;
    System.out.println((x < Long.MIN_VALUE) + " " + (x >= x) + " " + (x != x - 1) + " " + (x == 9223372036854775807L) + " " + (x > 7) + " " + (-3 < x));
    over(x);
    over(3L);
    over((Long) x);
    over(5);
    over(2.5f);
    Object o = x;
    System.out.println(o.equals(x) + " " + o.hashCode() + " " + (o instanceof Long) + " " + o);
    AtomicLong at = new AtomicLong(Long.MAX_VALUE - 1);
    System.out.println(at.incrementAndGet() + " " + at.incrementAndGet() + " " + at.addAndGet(-1) + " " + at.updateAndGet(v -> v / 2) + " " + at.get());
    Map<Long, Integer> m = new HashMap<>();
    for (long k = 1, n = 0; n < 6; n++, k *= 6364136223846793005L) m.merge(k, 1, Integer::sum);
    System.out.println(m);
    Set<Long> set = new TreeSet<>(Arrays.asList(x, 5L, Long.MIN_VALUE, 0L)); System.out.println(set);
    System.out.println(Long.toBinaryString(x) + " " + Long.toOctalString(-1L) + " " + Long.reverse(6L) + " " + Long.rotateLeft(x, 5) + " " + Long.rotateRight(6L, 3) + " " + Long.highestOneBit(x) + " " + Long.lowestOneBit(48L) + " " + Long.numberOfLeadingZeros(5L) + " " + Long.toUnsignedString(-1L) + " " + Long.divideUnsigned(-1L, 10) + " " + Long.remainderUnsigned(-1L, 10) + " " + Long.compareUnsigned(-1L, 5) + " " + Long.parseUnsignedLong("18446744073709551615") + " " + Long.reverseBytes(1L) + " " + Long.signum(x) + " " + Long.sum(x, 1) + " " + Long.valueOf("-9223372036854775808") + " " + Long.decode("0x7fffffffffffffff"));
    try { Long.parseLong("9223372036854775808"); } catch (NumberFormatException e) { System.out.println(e.getMessage()); }
    try { Math.addExact(x, 1L); } catch (ArithmeticException e) { System.out.println(e.getMessage()); }
    System.out.println(Math.multiplyHigh(x, x) + " " + Math.floorMod(-7L, 3) + " " + Math.floorDiv(x, -2L) + " " + Math.max(x, 1) + " " + Math.min(-x, 4) + " " + Math.round(1e18) + " " + Math.round(2.5) + " " + Math.toIntExact(77L));
    long[] had = new LongMethods().kept, copy = had.clone();
    copy[0] = x;
    copy[2] += x;
    total = copy[2];
    copy[1]--;
    System.out.println(Arrays.toString(copy) + " " + total + " " + Arrays.hashCode(copy) + " " + Arrays.equals(copy, new LongMethods().kept));
    for (long v : copy) total ^= v;
    System.out.println(total + " " + (total & 0xffL) + " " + (char) ('a' + (total & 7)) + " " + (1 << (total & 31)) + " " + (1L << 63) + " " + (1L << 64) + " " + (-1L >>> 1) + " " + (-1L >> 70) + " " + (5 & 0xFFFFFFFFFFL));
    StringBuilder sb = new StringBuilder();
    sb.append(x).append(' ').append(Long.MIN_VALUE).insert(0, 7L);
    System.out.println(sb);
    System.out.printf("%d %,d %20d|%-22d|%x %o%n", x, x, x, x, -x, x);
    long q = x > 5 ? x : 3;
    var w = x;
    w -= 9;
    System.out.println(q + " " + w + " " + Long.toString(x) + " " + Long.toString(-x, 2).length() + " " + ((Long) w).intValue() + " " + Long.valueOf(x).doubleValue() + " " + Objects.hash(x, 2) + " " + Objects.equals(x, w + 9) + " " + Double.doubleToLongBits(-0.0) + " " + (long) 1e30 + " " + (long) Double.NaN + " " + (long) -7.9f + " " + (int) 1e10);
  }
}
