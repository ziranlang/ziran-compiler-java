import java.util.*;
import java.util.function.*;

/** Values that an assignment to a field or an element of another object gets. */
public class Assigned {
  static class Node {
    List<String> names;
    Map<String, Integer> counts;
    HashMap<Integer, List<Double>> table;
    Function<Integer, Integer> step;
    Supplier<List<String>> make;
    Node next;
    Object any;
    Set<Long> ids = null;
    static Map<String, Node> all;
  }

  Node held;
  static List<Integer>[] rows = new List[2];

  Node node() {
    return held;
  }

  public static void main(String[] args) {
    Node n = new Node();
    n.names = new ArrayList<>(List.of("a", "b"));
    n.counts = new HashMap<>();
    n.counts.put("k", 1);
    n.table = new HashMap<>();
    n.table.put(1, new ArrayList<>());
    n.table.get(1).add(2.0);
    n.step = x -> x + 1;
    n.make = ArrayList::new;
    n.next = n.next == null ? new Node() : n.next;
    n.next.names = n.names.isEmpty() ? new ArrayList<>() : new LinkedList<>(n.names);
    n.next.ids = new TreeSet<>(Arrays.asList(3L, 2L));
    Node.all = new TreeMap<>();
    Node.all.put("n", n);
    Assigned a = new Assigned();
    a.held = n;
    a.node().counts = new LinkedHashMap<>(a.node().counts);
    a.node().counts.merge("k", 5, Integer::sum);
    (a.held).next.counts = Collections.emptyMap();
    rows[0] = new ArrayList<>();
    rows[0].add(7);
    rows[1] = new ArrayList<>(rows[0]);
    List<String> other, more;
    other = more = new ArrayList<>();
    other.add("x");
    n.any = new ArrayList<>(List.of(1));
    n.any = 2.0;
    System.out.println(n.names + " " + n.counts + n.table + n.step.apply(4) + n.make.get() + n.next.names + n.next.ids);
    System.out.println(Node.all.size() + " " + rows[0] + rows[1] + more + n.any + a.held.next.counts.size());
  }
}
