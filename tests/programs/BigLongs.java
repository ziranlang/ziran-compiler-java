import java.util.*;
/** A long keeps all of its 64 bits, in fields, boxes, collections and arrays. */
public class BigLongs {
  long field = Long.MAX_VALUE;
  static long hash(String s) { long h = 1125899906842597L; for (int i = 0; i < s.length(); i++) h = 31 * h + s.charAt(i); return h; }
  public static void main(String[] args) {
    long a = Long.MAX_VALUE, b = Long.MIN_VALUE, c = 0x9E3779B97F4A7C15L;
    System.out.println(a + " " + b + " " + c);
    System.out.println(a + 1);
    System.out.println(a * 3 + " " + a / 7 + " " + a % 10 + " " + (a >>> 3) + " " + (c ^ a) + " " + (int) c + " " + (c >> 7));
    System.out.println(new BigLongs().field + " " + hash("hello world"));
    Object o = a; Long boxed = c;
    System.out.println(o + " " + boxed + " " + boxed.equals(c) + " " + boxed.hashCode() + " " + Long.hashCode(a));
    List<Long> list = new ArrayList<>(); list.add(a); list.add(c);
    System.out.println(list + " " + list.contains(a) + " " + list.get(0).longValue());
    Map<Long, String> map = new HashMap<>(); map.put(a, "max"); map.put(a - 1, "less");
    System.out.println(map.get(Long.MAX_VALUE) + " " + map.get(9223372036854775806L) + " " + map.size());
    System.out.println(Long.parseLong("9223372036854775807") + " " + Long.toHexString(c) + " " + Long.toString(a, 36) + " " + String.valueOf(a) + " " + String.format("%d %x", a, c));
    System.out.println((double) a + " " + (float) c + " " + Math.max(a, c) + " " + Long.compare(a, c) + " " + Long.bitCount(c) + " " + Long.numberOfTrailingZeros(b));
    long[] arr = {a, b, c}; Arrays.sort(arr); System.out.println(Arrays.toString(arr));
    Random r = new Random(5);
    System.out.println(r.nextLong() + " " + Double.doubleToLongBits(0.1) + " " + Double.longBitsToDouble(4591870180066957722L));
  }
}
