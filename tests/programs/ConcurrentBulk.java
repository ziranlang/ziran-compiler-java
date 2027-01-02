import java.util.*;
import java.util.concurrent.*;
import java.util.random.*;
import java.util.stream.*;
public class ConcurrentBulk {
  public static void main(String[] x0) {
    ConcurrentHashMap<String, Integer> m = new ConcurrentHashMap<>();
    for (int i = 0; i < 9; i++)
      m.put("k" + i, i * i);
    m.forEach(100, (k, v) -> System.out.print(k + "=" + v + " "));
    System.out.println();
    m.forEach(100, (k, v) -> v > 20 ? k : null, s -> System.out.print(s));
    System.out.println();
    System.out.println(m.search(100, (k, v) -> v == 25 ? k : null)
        + m.searchKeys(100, k -> k.endsWith("7") ? "!" + k : null)
        + m.searchValues(100, v -> v > 900 ? v : null)
        + m.searchEntries(100, e -> e.getValue() == 4 ? e.getKey() : null));
    System.out.println(m.reduce(100, (k, v) -> v, Integer::sum) + " "
        + m.reduceKeys(100, (a, b) -> a.compareTo(b) > 0 ? a : b) + " "
        + m.reduceValues(100, Integer::max) + " "
        + m.reduceValues(100, v -> v * 2, (a, b) -> a + b) + " "
        + m.reduceEntries(100, e -> e.getValue(), Integer::sum));
    System.out.println(m.reduceToInt(100, (k, v) -> v, 0, Integer::sum) + " "
        + m.reduceToDouble(100, (k, v) -> v / 2.0, 0, Double::sum) + " "
        + m.reduceValuesToInt(100, v -> v, 0, Integer::max) + " "
        + m.reduceKeysToLong(100, k -> k.length(), 0, Long::sum) + " "
        + m.reduceEntriesToDouble(100, e -> e.getValue(), 1, (a, b) -> a + b));
    m.forEachKey(100, k -> System.out.print(k));
    m.forEachValue(100, v -> System.out.print(v + ";"));
    m.forEachEntry(100, e -> System.out.print(e));
    System.out.println(m.mappingCount());
    Enumeration<String> ks = m.keys();
    String t = "";
    while (ks.hasMoreElements())
      t += ks.nextElement();
    Enumeration<Integer> es = m.elements();
    int sum = 0;
    while (es.hasMoreElements())
      sum += es.nextElement();
    System.out.println(t + sum + m.contains(16) + m.contains(17));
    ConcurrentHashMap.KeySetView<String, Integer> view = m.keySet(7);
    view.add("new");
    System.out.println(m.get("new") + " " + view.contains("new") + view.remove("k0")
        + view.size() + view.getMappedValue() + view.getMap().size());
    try {
      m.keySet().add("x");
    } catch (UnsupportedOperationException e) {
      System.out.println("uoe");
    }
    Set<String> set = ConcurrentHashMap.newKeySet();
    set.add("a");
    set.add("b");
    System.out.println(set + " " + set.add("a") + set.contains("b") + set.hashCode()
        + set.equals(Set.of("a", "b")));
    var s2 = ConcurrentHashMap.<Integer>newKeySet(40);
    s2.addAll(List.of(4, 5, 4));
    System.out.println(s2.size() + s2.toString());
    for (String k : m.keySet())
      if (k.endsWith("3"))
        m.remove(k);
    System.out.println(m.keySet() + " " + m.values());
    Iterator<String> it = m.keySet().iterator();
    it.next();
    it.remove();
    System.out.println(m.size() + " " + m);
    Random r = new Random(5);
    System.out.println(r.ints(4, 0, 10).boxed().collect(Collectors.toList()) + " "
        + r.ints(3).sum() + " " + r.doubles(2).sum() + " " + r.longs(2, 5, 500).sum()
        + " " + r.ints(-5, 5).limit(3).sum() + " " + r.doubles(1, 2.0, 3.0).sum());
    SplittableRandom sp = new SplittableRandom(9);
    System.out.println(sp.ints(3, 0, 100).sum() + " " + sp.split().nextInt(1000) + " "
        + sp.splits(2).mapToInt(g -> g.nextInt(50)).sum() + " " + sp.longs(2).sum());
    RandomGenerator g = new Random(3);
    System.out.println(g.ints(2, 0, 9).sum() + " " + g.nextLong(50));
    try {
      r.ints(-1);
    } catch (IllegalArgumentException e) {
      System.out.println(e.getMessage());
    }
    try {
      r.ints(5, 5);
    } catch (IllegalArgumentException e) {
      System.out.println(e.getMessage());
    }
  }
}
