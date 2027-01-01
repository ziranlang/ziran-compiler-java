import java.util.*;
import java.util.function.*;
import java.util.stream.*;
/** Numbers and characters keep their class and their text as objects. */
public class NumberTexts {
  static void part0(String[] args) {
    Object o = 10f; System.out.println(o);
  }
  static void part1(String[] args) {
    Object o = 10f;
    System.out.println("" + o + (o instanceof Float) + (o instanceof Integer) + o.getClass().getSimpleName());
  }
  static void part2(String[] args) {
    Object o = 10.0; System.out.println(o + " " + (double) o);
  }
  static void part3(String[] args) {
    Object o = 'c'; System.out.println(o + " " + (o instanceof Character));
  }
  static void part4(String[] args) {
    Object o = 5L; System.out.println(o + " " + (o instanceof Long) + o.equals(5) + o.equals(5L));
  }
  static void part5(String[] args) {
    Object[] a = {1, 2f, 3.0, 'x', 4L, "s", true};
    for (Object e : a) System.out.print(e + ":" + e.getClass().getSimpleName() + " ");
    System.out.println();
  }
  static void part6(String[] args) {
    java.util.List<Object> l = new java.util.ArrayList<>();
    l.add(1f);
    l.add(2);
    l.add('c');
    System.out.println(l);
  }
  static void part7(String[] args) {
    java.util.Map<String, Object> m = new java.util.HashMap<>();
    m.put("a", 1f);
    m.put("b", 2.0);
    System.out.println(m + " " + (float) m.get("a"));
  }
  static void part8(String[] args) {
    System.out.println(String.valueOf((Object) 3f));
    System.out.println(java.util.Objects.toString(4.0));
  }
  static void part9(String[] args) {
    Object o = 10f; float g = (Float) o; System.out.println(g * 2);
  }
  static void part10(String[] args) {
    Object o = true ? 1 : 2.0; System.out.println(o);
  }
  static void part11(String[] args) {
    Comparable<Float> c = 2f; System.out.println(c.compareTo(1f) + " " + c);
  }
  static void part12(String[] args) {
    System.out.printf("%s %s%n", 1f, 2.0);
  }
  static void part13(String[] args) {
    System.out.println(String.format("%s|%s|%s", 1f, 'c', 3L));
  }
  static void part14(String[] args) {
    System.out.println(java.util.Arrays.asList(1f, 2f) + " " + java.util.List.of(1.0, 2.0));
  }
  static void part15(String[] args) {
    Supplier<Object> s = () -> 7f; System.out.println(s.get());
  }
  static void part16(String[] args) {
    Function<Integer, Object> s = q -> 7f; System.out.println(s.apply(1));
  }
  static void part17(String[] args) {
    List<Character> l = List.of('a', 'b');
    System.out.println(l.stream().map(String::valueOf).collect(Collectors.toList()));
  }
  static void part18(String[] args) {
    List<Character> l = List.of('a', 'b');
    System.out.println(l.stream().map(c -> String.valueOf(c)).collect(Collectors.toList()));
  }
  static void part19(String[] args) {
    List<Character> l = List.of('a', 'b');
    System.out.println(l.stream().map(Object::toString).collect(Collectors.toList()));
  }
  static void part20(String[] args) {
    List<Character> l = List.of('a', 'b');
    System.out.println(l.stream().map(Character::toUpperCase).collect(Collectors.toList()));
  }
  static void part21(String[] args) {
    List<Character> l = List.of('a', 'b');
    System.out.println(l.stream().map(Character::isLetter).collect(Collectors.toList()));
  }
  static void part22(String[] args) {
    List<Float> l = List.of(1f, 2f);
    System.out.println(l.stream().map(String::valueOf).collect(Collectors.toList()));
  }
  static void part23(String[] args) {
    List<Float> l = List.of(1f, 2f);
    System.out.println(l.stream().map(Object::toString).collect(Collectors.toList()) + " " + l.stream().map(c -> "<" + c + ">").toList());
  }
  static void part24(String[] args) {
    List<Double> l = List.of(1.0, 2.5);
    l.forEach(System.out::println);
    l.forEach(v -> System.out.println(v));
    System.out.println(l.stream().mapToDouble(Double::doubleValue).sum());
  }
  static void part25(String[] args) {
    List<Double> l = new ArrayList<>(List.of(3.0, 1.0));
    Collections.sort(l);
    System.out.println(l + " " + Collections.max(l) + " " + l.stream().max(Double::compare).get() + l.stream().reduce(0.0, Double::sum));
  }
  static void part26(String[] args) {
    Map<String, Double> m = new TreeMap<>(Map.of("a", 1.0));
    m.forEach((k, v) -> System.out.println(k + v));
    m.merge("a", 2.0, Double::sum);
    System.out.println(m + " " + m.values() + " " + m.getOrDefault("b", 0.0));
  }
  static void part27(String[] args) {
    Double[] a = {1.0, 2.5};
    System.out.println(Arrays.toString(a) + Arrays.asList(a));
    Character[] c = {'a'};
    System.out.println(Arrays.toString(c));
    float[] f = {1f};
    System.out.println(Arrays.toString(f));
  }
  static void part28(String[] args) {
    Iterator<Float> it = List.of(1f, 2f).iterator();
    while (it.hasNext()) System.out.print(it.next() + " ");
    System.out.println();
    for (Float q : Set.of(5f)) System.out.println(q);
  }
  static void part29(String[] args) {
    System.out.println(Map.of("a", 1f) + " " + Map.entry("k", 2.0) + " " + new AbstractMap.SimpleEntry<>("k", 3f) + " " + Collections.nCopies(2, 1.0) + Collections.singletonList('c'));
  }
  static void part30(String[] args) {
    List<List<Double>> l = new ArrayList<>();
    l.add(List.of(1.0));
    l.add(new ArrayList<>());
    System.out.println(l + " " + l.get(0));
    Deque<Character> q = new ArrayDeque<>();
    q.push('a');
    q.push('b');
    System.out.println(q + " " + q.pop() + q);
  }
  static void part31(String[] args) {
    Optional<Double> o = Optional.of(1.0);
    System.out.println(o + " " + o.get() + " " + o.map(v -> v + 1) + " " + OptionalDouble.of(2));
  }
  static void part32(String[] args) {
    String s = String.join(",", Stream.of(1.0, 2.0).map(Object::toString).toList());
    System.out.println(s + String.format("%s", List.of(1.0)) + Objects.toString(List.of('c')));
  }
  static void part33(String[] args) {
    Set<Character> v = new TreeSet<>();
    for (char c : "hello".toCharArray()) v.add(c);
    System.out.println(v + " " + v.contains('h'));
    StringBuilder b = new StringBuilder();
    for (char c : v) b.append(c);
    System.out.println(b.reverse());
  }
  static void part34(String[] args) {
    int[] a = new int[4];
    Arrays.setAll(a, i -> i * i);
    System.out.println(Arrays.toString(a) + Arrays.stream(a).sum());
  }
  static void part35(String[] args) {
    double[] a = new double[3];
    Arrays.setAll(a, i -> i / 2.0);
    System.out.println(Arrays.toString(a) + Arrays.stream(a).max().getAsDouble());
  }
  static void part36(String[] args) {
    String[] a = new String[3];
    Arrays.setAll(a, i -> "s" + i);
    System.out.println(Arrays.toString(a) + Arrays.stream(a).collect(Collectors.joining()));
  }
  static void part37(String[] args) {
    int[] a = {1, 2, 3, 4};
    Arrays.parallelPrefix(a, (x, y) -> x + y);
    System.out.println(Arrays.toString(a) + Arrays.stream(a, 1, 3).sum());
  }
  static void part38(String[] args) {
    int[][] a = {{1, 2}, {3}};
    System.out.println(Arrays.deepToString(a) + Arrays.deepEquals(a, new int[][] {{1, 2}, {3}}));
  }
  static void part39(String[] args) {
    String[] a = {"b", "a"};
    Arrays.sort(a, Comparator.reverseOrder());
    System.out.println(Arrays.asList(a) + " " + Arrays.equals(a, new String[] {"b", "a"}) + Arrays.hashCode(a));
    Object[] o = {1, "x"};
    System.out.println(Arrays.hashCode(o) + " " + Arrays.equals(o, new Object[] {1, "x"}));
  }
  static void part40(String[] args) {
    Object[] o = Arrays.copyOf(new Object[] {1f, 'c'}, 3);
    System.out.println(Arrays.toString(o));
    Integer[] n = {3, 1, 2};
    Arrays.sort(n, Collections.reverseOrder());
    System.out.println(Arrays.toString(n) + Arrays.binarySearch(new int[] {1, 3, 5}, 3));
    Arrays.fill(n, 7);
    System.out.println(Arrays.toString(n));
  }
  static void part41(String[] args) {
    float[][] f = {{1f}, null};
    System.out.println(Arrays.deepToString(f));
    String[][] s = {{"a"}};
    System.out.println(Arrays.deepToString(s));
    Object[] o = {1f, new Object[] {2.0, 'c'}, null};
    System.out.println(Arrays.deepToString(o));
  }
  static void part42(String[] args) {
    int n = 66;
    char c = args.length == 0 ? 'x' : 0;
    System.out.println(c + "" + (args.length == 0 ? 'a' : n) + (args.length > 0 ? 65 : 'b') + (char) (args.length > 0 ? 65 : n));
    boolean q = (args.length == 0 ? 'a' : 1) == 'a';
    System.out.println(q);
  }
  static void part43(String[] args) {
    int[] a = {1, 2, 3, 4};
    Arrays.parallelPrefix(a, 1, 3, Integer::sum);
    System.out.println(Arrays.toString(a));
    Integer[] b = {1, 2};
    Arrays.setAll(b, i -> b[i] + 1);
    Arrays.parallelPrefix(b, (x, y) -> x * y);
    System.out.println(Arrays.toString(b));
    long[] c = new long[2];
    Arrays.parallelSetAll(c, i -> i + 5L);
    System.out.println(Arrays.toString(c));
  }
  static void part44(String[] args) {
    try { Arrays.parallelPrefix(new int[2], 1, 5, (p, q) -> p); } catch (ArrayIndexOutOfBoundsException e) { System.out.println("range"); }
  }
  static void part45(String[] args) {
    Object o = true ? 1 : 2.0;
    System.out.println(o + " " + (true ? 1 : 2.0) + " " + (true ? 'a' : 0) + " " + (false ? 1 : 'b') + " " + (true ? null : 0));
  }
  static void part46(String[] args) {
    int i = 3;
    double d = i;
    Object o = d;
    float f = i;
    Object p = f;
    System.out.println(o + " " + p + " " + (d == i) + o.equals(p));
  }
  static void part47(String[] args) {
    Object o = 'a' + 1;
    Object p = (char) ('a' + 1);
    System.out.println(o + " " + p + " " + (Object) (byte) 3 + " " + (Object) (1 / 2.0));
  }
  static void part48(String[] args) {
    Object o = null;
    System.out.println(o instanceof Float);
    o = 1f;
    o = (Float) o + 1;
    System.out.println(o);
    o = 1.0 + (Double) (Object) 2.0;
    System.out.println(o);
  }
  static void part49(String[] args) {
    List<Object> l = new ArrayList<>();
    l.add(1f);
    l.add('c');
    l.set(0, 2.0);
    l.add(1, 3L);
    System.out.println(l + " " + l.remove((Object) 2.0) + l);
    for (Object q : l) System.out.print(q + ";");
    System.out.println(l.get(0).equals(3L));
  }
  static void part50(String[] args) {
    Map<Object, Object> m = new HashMap<>();
    m.put('a', 1f);
    m.put(1, 2.0);
    m.put(2.0, 'z');
    System.out.println(m.get('a') + " " + m.get(1) + " " + m.get(2.0) + " " + m.get(2) + " " + m.containsKey('a') + m.containsKey(97) + m.size());
  }
  static void part51(String[] args) {
    Set<Object> s = new HashSet<>(List.of(1, 1.0, 1f, 1L, 'a'));
    System.out.println(s.size() + " " + s.contains(1f) + s.contains(1L) + s.contains(2));
  }
  static void part52(String[] args) {
    Object o = 2.0;
    switch (o) { case Double d when d > 1 -> System.out.println("d" + d); case Double d -> System.out.println("small"); default -> System.out.println("x"); }
  }
  static void part53(String[] args) {
    Number[] n = {1, 2.5f, 3.0, 4L};
    double t = 0;
    for (Number x : n) { t += x.doubleValue(); System.out.print(x + " "); } System.out.println(t);
    List<Number> l = List.of(1, 2.0);
    System.out.println(l);
  }
  static void part54(String[] args) {
    Object o = Integer.valueOf(5);
    Object p = Double.valueOf(5);
    Object q = Float.parseFloat("5");
    System.out.println(o + " " + p + " " + q + " " + o.hashCode() + " " + p.hashCode() + " " + q.hashCode());
  }
  static void part55(String[] args) {
    var l = new ArrayList<Comparable>();
    l.add(1.0);
    l.add("s");
    System.out.println(l);
    Comparable c = 'x';
    System.out.println(c + " " + c.compareTo('y'));
    Object u = c;
    System.out.println(u);
  }
  static void part56(String[] args) {
    Object o = 1.5;
    String s = "" + o;
    s += 2f;
    s += 'c';
    s += o;
    System.out.println(s + String.valueOf(o).length());
    StringBuilder b = new StringBuilder().append(o).append((Object) 'x').insert(0, 3.0);
    System.out.println(b);
  }
  static void part57(String[] args) {
    Optional<Object> o = Optional.of(1f);
    System.out.println(o + " " + o.get() + " " + o.map(x -> x instanceof Float));
    Object x = o.orElse(2.0);
    System.out.println(x);
  }
  static void part58(String[] args) {
    System.out.println(Stream.of(1, 2.0, 'c').map(Object::toString).collect(Collectors.joining(",")));
    System.out.println(Stream.of(1, 2.0f).map(x -> x.getClass().getSimpleName()).toList());
    System.out.println(Arrays.asList(1, 2.0));
  }
  static void part59(String[] args) {
    Object a = 1, b = 1, c = 1.0, d = 1.0;
    System.out.println((a == b) + " " + a.equals(b) + " " + c.equals(d) + " " + a.equals(c) + " " + Objects.equals(c, d));
    Integer z = 5;
    Object y = z;
    System.out.println(y.equals(5) + " " + (y instanceof Number));
  }
  static void part60(String[] args) {
    Object o = 7;
    long l = (Integer) o;
    double d = (Integer) o;
    int k = ((Number) o).intValue();
    float f = ((Number) (Object) 2.5).floatValue();
    System.out.println(l + " " + d + " " + k + " " + f);
  }
  static void part61(String[] args) {
    List<Integer> l = List.of(3, 1); System.out.println(l.stream().max(Integer::compare).get() + 2);
  }
  static void part62(String[] args) {
    List<Integer> l = List.of(3, 1); System.out.println(l.stream().max((a, b) -> a - b).get() + 2);
  }
  static void part63(String[] args) {
    List<Integer> l = List.of(3, 1);
    int x = l.stream().max(Integer::compare).get();
    System.out.println(x);
  }
  static void part64(String[] args) {
    List<Integer> l = List.of(3, 1);
    Optional<Integer> x = l.stream().max(Integer::compare);
    System.out.println(x);
  }
  static void part65(String[] args) {
    List<Integer> l = List.of(3, 1);
    Stream<Integer> q = l.stream();
    System.out.println(q.max(Integer::compare).get() + 2);
  }
  static void part66(String[] args) {
    List<Integer> l = List.of(3, 1); System.out.println(l.stream().reduce(0, Integer::sum));
  }
  static void part67(String[] args) {
    List<Integer> l = List.of(3, 1);
    System.out.println(l.stream().filter(v -> v > 1).findFirst().get() + 2);
  }
  static void part68(String[] args) {
    System.out.println(Stream.of(3, 1).max(Integer::compare).get() + 2);
  }
  static void part69(String[] args) {
    List<String> l = List.of("3", "1");
    System.out.println(l.stream().max(String::compareTo).get().length());
  }
  static void part70(String[] args) {
    System.out.println(Map.of("a", 1f) + " " + Map.of('x', 1, 'y', 2).get('x') + " " + new TreeMap<>(Map.of("a", 1, "b", 2.0)) + " " + new TreeMap<>(Map.of("k", "v", "l", 2)));
  }
  static void part71(String[] args) {
    Map<String, Object> m = Map.of("f", 1f);
    System.out.println(m + " " + (m.get("f") instanceof Float));
    Map<String, Double> d = Map.of("f", 1.0);
    System.out.println(d.get("f") + 1);
  }
  static void part72(String[] args) {
    List<Double> l = List.of(3.0, 1.0);
    System.out.println(l.stream().max(Double::compare).get());
    System.out.println(l.stream().reduce(0.0, Double::sum));
  }
  public static void main(String[] args) {
    part0(args);
    part1(args);
    part2(args);
    part3(args);
    part4(args);
    part5(args);
    part6(args);
    part7(args);
    part8(args);
    part9(args);
    part10(args);
    part11(args);
    part12(args);
    part13(args);
    part14(args);
    part15(args);
    part16(args);
    part17(args);
    part18(args);
    part19(args);
    part20(args);
    part21(args);
    part22(args);
    part23(args);
    part24(args);
    part25(args);
    part26(args);
    part27(args);
    part28(args);
    part29(args);
    part30(args);
    part31(args);
    part32(args);
    part33(args);
    part34(args);
    part35(args);
    part36(args);
    part37(args);
    part38(args);
    part39(args);
    part40(args);
    part41(args);
    part42(args);
    part43(args);
    part44(args);
    part45(args);
    part46(args);
    part47(args);
    part48(args);
    part49(args);
    part50(args);
    part51(args);
    part52(args);
    part53(args);
    part54(args);
    part55(args);
    part56(args);
    part57(args);
    part58(args);
    part59(args);
    part60(args);
    part61(args);
    part62(args);
    part63(args);
    part64(args);
    part65(args);
    part66(args);
    part67(args);
    part68(args);
    part69(args);
    part70(args);
    part71(args);
    part72(args);
  }
}
