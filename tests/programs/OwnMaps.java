import java.util.*;
public class OwnMaps implements Map<Object, Object> {
  Map<Object, Object> map = new HashMap<>();
  public Object get(Object k) {
    return map.get(k);
  }
  public Object put(Object k, Object v) {
    return map.put(k, v);
  }
  public Object remove(Object k) {
    return map.remove(k);
  }
  public boolean containsKey(Object k) {
    return map.containsKey(k);
  }
  public boolean containsValue(Object k) {
    return map.containsValue(k);
  }
  public void putAll(Map<?, ?> m) {
    for (Map.Entry<?, ?> e : m.entrySet())
      put(e.getKey(), e.getValue());
  }
  public void clear() {
    map.clear();
  }
  public int size() {
    return map.size();
  }
  public boolean isEmpty() {
    return map.isEmpty();
  }
  public Set<Object> keySet() {
    return map.keySet();
  }
  public Collection<Object> values() {
    return map.values();
  }
  public Set<Map.Entry<Object, Object>> entrySet() {
    return map.entrySet();
  }
  public static void main(String[] a) {
    OwnMaps m = new OwnMaps();
    m.put("a", 1);
    System.out.println(m.getOrDefault("b", 5) + " " + m.size());
    m.forEach((k, v) -> System.out.println(k + "=" + v));
    Map<Object, Object> x = m;
    x.putIfAbsent("c", 2);
    System.out.println(x.get("c"));
    Object o = m;
    System.out.println(o instanceof Map);
    System.out.println(
        ((Object) java.nio.ByteBuffer.allocate(1)) instanceof Comparable);
  }
}
