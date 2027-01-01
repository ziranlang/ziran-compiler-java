import java.util.*;
public class AbstractMaps {
  static class M extends AbstractMap<String, Integer> {
    final ArrayList<Map.Entry<String, Integer>> list = new ArrayList<>();
    public Set<Map.Entry<String, Integer>> entrySet() {
      return new AbstractSet<Map.Entry<String, Integer>>() {
        public Iterator<Map.Entry<String, Integer>> iterator() {
          return list.iterator();
        }
        public int size() {
          return list.size();
        }
      };
    }
    public Integer put(String k, Integer v) {
      for (Map.Entry<String, Integer> e : list)
        if (e.getKey().equals(k))
          return e.setValue(v);
      list.add(new AbstractMap.SimpleEntry<>(k, v));
      return null;
    }
  }
  public static void main(String[] a) {
    M m = new M();
    m.put("a", 1);
    m.put("b", 2);
    m.put("a", 3);
    System.out.println(m + " " + m.size() + " " + m.get("a") + " " + m.get("x")
        + m.containsKey("b") + m.containsValue(3) + " " + m.keySet() + m.values() + " "
        + m.getOrDefault("q", 9));
    m.merge("b", 5, Integer::sum);
    m.computeIfAbsent("c", k -> 8);
    m.remove("a");
    System.out.println(
        m + " " + m.hashCode() + m.equals(Map.of("b", 7, "c", 8)) + " " + m.isEmpty());
    m.replaceAll((k, v) -> v * 2);
    m.forEach((k, v) -> System.out.print(k + v + ";"));
    m.clear();
    System.out.println(m);
    try {
      new AbstractMap<String, String>() {
        public Set<Map.Entry<String, String>> entrySet() {
          return new HashSet<>();
        }
      }.put("x", "y");
    } catch (UnsupportedOperationException e) {
      System.out.println(e);
    }
  }
}
