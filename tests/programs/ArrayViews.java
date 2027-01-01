import java.util.*;
public class ArrayViews {
  static int sum(int... v) {
    int s = 0;
    for (int x : v) s += x;
    return s;
  }
  static String join(String sep, Object... v) {
    StringBuilder b = new StringBuilder();
    for (Object o : v) b.append(o).append(sep);
    return b.toString();
  }
  static <T> int size(T... v) {
    return v.length;
  }
  public static void main(String[] args) {
    Float[] v = {1f, 2f};
    List<Float> l = Arrays.asList(v);
    System.out.println(l.get(1));
    v[1] = 7f;
    System.out.println(l.get(1) + Collections.max(l));
    System.out.println(sum() + " " + sum(3) + sum(1, 2, 3) + sum(new int[] {4, 5}));
    System.out.println(join(",") + join("-", "a", 2, null)
        + join("+", (Object[]) new String[] {"p", "q"}));
    System.out.println(size() + size(1, 2) + size(new String[] {"x", "y", "z"})
        + size(new int[] {1, 2, 3, 4}));
    List<List<Integer>> grid = new ArrayList<>();
    for (int i = 0; i < 3; i++) {
      grid.add(new ArrayList<>());
      grid.get(i).add(i * i);
    }
    System.out.println(grid);
    int total = 0;
    for (List<Integer> row : grid)
      for (int x : row) total += x;
    System.out.println(total);
    Map<String, List<Integer>> groups = new TreeMap<>();
    for (int i = 0; i < 6; i++)
      groups.computeIfAbsent(i % 2 == 0 ? "even" : "odd", k -> new ArrayList<>()).add(i);
    System.out.println(groups);
    List<Map.Entry<String, Integer>> es = new ArrayList<>();
    Map<String, Integer> m = new HashMap<>();
    m.put("a", 3);
    m.put("b", 1);
    m.put("c", 2);
    es.addAll(m.entrySet());
    es.sort((a, b) -> a.getValue() - b.getValue());
    System.out.println(es);
    Collections.sort(es, (a, b) -> b.getValue().compareTo(a.getValue()));
    System.out.println(es.get(0).getKey());
    String[] arr = m.keySet().toArray(new String[0]);
    System.out.println(arr.length + arr[0]);
    Integer best = null;
    for (Integer x : m.values())
      if (best == null || x > best)
        best = x;
    System.out.println(best);
    Iterator<Map.Entry<String, Integer>> it = m.entrySet().iterator();
    while (it.hasNext())
      if (it.next().getValue() < 2)
        it.remove();
    System.out.println(m);
    long[] ls = {5L, 7L};
    long t = 0;
    for (long x : ls) t += x;
    System.out.println(t);
    char[] cs = {'a', 'b'};
    for (char c : cs) System.out.println(c);
    List<Character> ch = new ArrayList<>();
    for (char c : "hey".toCharArray()) ch.add(c);
    System.out.println(ch.get(0));
    char c0 = ch.get(1);
    System.out.println(c0);
  }
}
