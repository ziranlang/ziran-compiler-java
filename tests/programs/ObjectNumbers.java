import java.util.*;
import java.util.function.*;
import java.util.stream.*;
/** Numbers and characters of every class in variables of type Object. */
public class ObjectNumbers {
  static class Entry { Object value; final Object[] more; Entry(Object value, Object... more) { this.value = value; this.more = more; } Object get() { return value; }
    @Override public boolean equals(Object o) { return o instanceof Entry e && Objects.equals(value, e.value); }
    @Override public int hashCode() { return Objects.hash(value, 2.5f, 'x'); }
    @Override public String toString() { return "Entry(" + value + ", " + Arrays.toString(more) + ")"; } }
  static String kind(Object o) { return switch (o) { case Integer i -> "int " + (i + 1); case Float f -> "float " + (f + 1); case Double d -> "double " + d / 2; case Character c -> "char " + (char) (c + 1); case Long l -> "long " + l * 2; case String s -> "text " + s.length(); default -> "other"; }; }
  static String test(Object o) { if (o instanceof Float f && f > 1) return "big float " + f * 2; if (o instanceof Number n) return "number " + n.intValue() + " " + n; if (o instanceof Character) return "character " + o; return "none"; }
  static <T> T same(T value) { return value; }
  static void all(Object... values) { for (Object v : values) System.out.print(v + " " + kind(v) + "; "); System.out.println(); }
  enum Level { LOW }
  public static void main(String[] args) {
    all(1, 2f, 3.0, 'x', 5L, "six", 7.5f, 8.25, true, null == args);
    for (Object o : new Object[] {1, 2f, 3.5, 'c', 9L, (short) 4, (byte) 5, "no"}) System.out.print(test(o) + "; ");
    System.out.println();
    Entry e = new Entry(3f, 'a', 1.0, 2);
    System.out.println(e + " " + e.equals(new Entry(3f)) + " " + e.equals(new Entry(3.0)) + " " + e.hashCode());
    e.value = 4.0;
    System.out.println(e.value + " " + e.get() + " " + (Double) e.value + " " + ((double) e.get() + 1));
    e.value = 'q';
    char c = (Character) e.value;
    System.out.println(c + " " + (char) e.get() + " " + (e.value.equals('q')) + e.value.hashCode());
    List<Object> mixed = new ArrayList<>(Arrays.asList(1, 2.0, 'c', 4f, 5L));
    System.out.println(mixed + " " + mixed.contains(2.0) + mixed.contains(2) + mixed.contains('c') + mixed.contains(5L) + mixed.contains(5) + mixed.indexOf(4f));
    Map<String, Object> options = new LinkedHashMap<>();
    options.put("size", 12f);
    options.put("name", "box");
    options.put("count", 3);
    options.put("letter", 'z');
    System.out.println(options + " " + options.containsValue(12f) + options.containsValue(12) + " " + ((Float) options.get("size") + 1) + " " + (int) options.get("count"));
    for (Map.Entry<String, Object> p : options.entrySet()) if (p.getValue() instanceof Float f) System.out.println(p.getKey() + "=" + f);
    List<Double> reals = new ArrayList<>();
    reals.add(1.0);
    reals.add(2.5);
    System.out.println(reals + " " + reals.contains(1.0) + " " + reals.get(0) + " " + reals.toString() + " " + String.valueOf(reals));
    Map<Character, List<Float>> deep = new TreeMap<>();
    deep.computeIfAbsent('k', k -> new ArrayList<>()).add(3f);
    System.out.println(deep + " " + deep.get('k') + " " + deep.keySet() + " " + deep.entrySet());
    Object o = reals.get(0);
    Object p = same(6f);
    System.out.println(o + " " + o.getClass().getName() + " " + p);
    Number n = 3.0;
    Object q = n;
    System.out.println(q + " " + q.equals(3.0) + " " + (q instanceof Double));
    try { Object w = 1.5f; Integer bad = (Integer) w; System.out.println(bad); } catch (ClassCastException x) { System.out.println("no cast"); }
    try { Object w = "s"; float bad = (float) w; System.out.println(bad); } catch (ClassCastException x) { System.out.println("no cast"); }
    Comparable<Double> cmp = 2.0;
    System.out.println(cmp + " " + cmp.compareTo(3.0) + " " + Optional.of(4.0) + " " + Optional.of('o') + " " + Set.of(1f));
    Object[] row = {1f, 'r', 2L};
    row[0] = 9.0;
    System.out.println(Arrays.toString(row) + " " + Arrays.asList(row) + " " + String.format("%s %c %d %.1f", row[0], row[1], row[2], row[0]));
    StringBuilder b = new StringBuilder();
    b.append(row[0]).append(row[1]).append(reals);
    System.out.println(b + " " + Objects.hash(1.0, 2f, 'c', 4) + " " + Objects.equals(1f, 1.0) + Objects.equals(row[1], 'r') + " " + Objects.toString(row[0]));
    Function<Integer, Object> fn = i -> i % 2 == 0 ? (Object) (i * 1.0) : (Object) 'o';
    System.out.println(fn.apply(2) + " " + fn.apply(1));
    Supplier<Object> s = () -> 7f;
    System.out.println(s.get());
    Supplier<Object> t = () -> { return 7.0; };
    System.out.println(t.get());
    System.out.println(Stream.of(1.0, 2.0).map(v -> v * 2).collect(Collectors.toList()) + " " + Stream.of(1, 2).map(v -> v / 2f).collect(Collectors.toList()) + " " + Stream.of("a", "b").map(v -> v.charAt(0)).collect(Collectors.toList()));
    System.out.println(DoubleStream.of(1, 2).boxed().collect(Collectors.toList()) + " " + Stream.of(3f, 1f).sorted().toList() + " " + Stream.of('b', 'a').sorted(Comparator.reverseOrder()).toList());
    Object big = 1L << 40;
    long l = (Long) big;
    System.out.println(big + " " + (l + 1) + " " + (big instanceof Long) + (big instanceof Integer) + " " + big.hashCode());
  }
}
