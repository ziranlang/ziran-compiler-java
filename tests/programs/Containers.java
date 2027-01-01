import java.util.*;
public class Containers {
  enum Color { RED, GREEN, BLUE }
  static class P {
    final int x, y;
    P(int x, int y) {
      this.x = x;
      this.y = y;
    }
    public boolean equals(Object o) {
      return o instanceof P && ((P) o).x == x && ((P) o).y == y;
    }
    public int hashCode() {
      return 31 * x + y;
    }
    public String toString() {
      return x + ":" + y;
    }
  }
  static void maps() {
    Map<String, Integer> m = new HashMap<>();
    String[] words = {"apple", "pear", "fig", "banana", "kiwi", "plum", "grape", "lemon",
        "lime", "mango", "nut", "olive", "peach", "date", "melon", "berry", "cherry",
        "quince"};
    for (String w : words) m.put(w, w.length());
    System.out.println(m);
    for (Map.Entry<String, Integer> e : m.entrySet()) {
      System.out.println(e.getKey() + e.getValue() + " ");
      e.setValue(e.getValue() + 1);
    }
    System.out.println(m.get("fig") + " " + m.get("none") + " "
        + m.getOrDefault("none", 7) + m.containsKey("fig") + m.containsValue(99));
    m.merge("fig", 10, (a, b) -> a + b);
    m.computeIfAbsent("new", k -> k.length());
    m.computeIfPresent("new", (k, v) -> v + 1);
    m.putIfAbsent("new", 0);
    System.out.println(m.get("fig") + " " + m.get("new") + " " + m.size() + " "
        + m.remove("fig") + m.remove("fig"));
    m.keySet().removeIf(k -> k.length() > 4);
    System.out.println(m + " " + m.keySet() + m.values());
    Map<P, String> g = new HashMap<P, String>();
    for (int i = 0; i < 20; i++) g.put(new P(i % 5, i), "v" + i);
    System.out.println(g.get(new P(3, 13)) + g.containsKey(new P(1, 2)) + g);
    LinkedHashMap<String, Integer> l = new LinkedHashMap<>();
    l.put("z", 1);
    l.put("a", 2);
    l.put("m", 3);
    l.put("z", 4);
    l.remove("a");
    l.put("a", 5);
    System.out.println(l);
    LinkedHashMap<Integer, Integer> lru =
        new LinkedHashMap<Integer, Integer>(16, 0.75f, true) {
          protected boolean removeEldestEntry(Map.Entry<Integer, Integer> e) {
            return size() > 3;
          }
        };
    for (int i = 0; i < 4; i++) {
      lru.put(i, i * i);
      lru.get(1);
    }
    System.out.println(lru);
    TreeMap<Integer, String> t = new TreeMap<>();
    for (int i = 0; i < 40; i++) t.put((i * 17) % 41, "t" + i);
    for (int i = 0; i < 40; i += 3) t.remove(i);
    System.out.println(t + " " + t.firstKey() + t.lastKey() + " " + t.floorKey(3)
        + t.ceilingKey(3) + t.lowerKey(5) + t.higherKey(5) + t.floorKey(0)
        + t.pollFirstEntry().getValue());
    EnumMap<Color, String> em = new EnumMap<Color, String>(Color.class);
    em.put(Color.BLUE, "b");
    em.put(Color.RED, "r");
    System.out.println(em);
    Map<Color, Integer> cm = new TreeMap<Color, Integer>();
    cm.put(Color.GREEN, 1);
    cm.put(Color.RED, 0);
    for (Color c : cm.keySet()) System.out.println(c + " ");
    System.out.println(cm.equals(new HashMap<Color, Integer>(cm)));
    try {
      for (String k : m.keySet()) m.put(k + "x", 1);
    } catch (ConcurrentModificationException e) {
      System.out.println("CME");
    }
  }
  static void sets() {
    Set<Integer> s = new HashSet<Integer>();
    for (int i = 0; i < 30; i++) s.add(i * 7919 % 1009);
    System.out.println(
        s + " " + s.size() + s.contains(7919 % 1009) + s.add(0) + s.remove(0));
    Set<String> t = new TreeSet<String>(Arrays.asList("q", "b", "z", "a"));
    System.out.println(t);
    TreeSet<Integer> n = new TreeSet<Integer>(Collections.reverseOrder());
    n.add(3);
    n.add(9);
    n.add(5);
    System.out.println(n + " " + n.first() + n.last() + n.pollFirst() + n.higher(5));
    Set<Integer> a = new LinkedHashSet<Integer>(Arrays.asList(5, 3, 1)),
                 b = new HashSet<Integer>(Arrays.asList(1, 3, 5));
    System.out.println(a + "" + a.equals(b) + (a.hashCode() == b.hashCode()));
    a.retainAll(Arrays.asList(3, 4));
    System.out.println(a);
  }
  static void queues() {
    Queue<Integer> q = new LinkedList<Integer>();
    q.add(1);
    q.offer(2);
    q.add(3);
    System.out.println(q.poll() + q.peek() + " " + q + q.size());
    while (!q.isEmpty()) System.out.println(q.remove());
    System.out.println(q.poll());
    Deque<String> d = new ArrayDeque<String>();
    for (int i = 0; i < 20; i++) {
      d.addFirst("f" + i);
      d.addLast("l" + i);
    }
    d.pop();
    d.pollLast();
    System.out.println(d + d.peekFirst() + d.peekLast());
    Iterator<String> it = d.descendingIterator();
    it.next();
    it.remove();
    System.out.println(it.next());
    Stack<Integer> st = new Stack<Integer>();
    st.push(4);
    st.push(5);
    System.out.println(st.peek() + st.pop() + " " + st + st.empty() + st.search(4));
    st.pop();
    try {
      st.pop();
    } catch (EmptyStackException e) {
      System.out.println("empty " + e.getMessage());
    }
    PriorityQueue<Integer> p = new PriorityQueue<Integer>();
    int[] v = {5, 2, 9, 1, 7, 3, 8, 6, 4};
    for (int x : v) p.add(x);
    System.out.println(p);
    p.remove(2);
    StringBuilder o = new StringBuilder();
    while (p.size() > 0) o.append(p.poll()).append(',');
    System.out.println(o);
    PriorityQueue<P> pp = new PriorityQueue<P>((a, b) -> a.y - b.y);
    pp.add(new P(1, 9));
    pp.add(new P(2, 3));
    System.out.println(pp.poll());
    PriorityQueue<P> pq = new PriorityQueue<P>(11, new Comparator<P>() {
      public int compare(P a, P b) {
        return b.x - a.x;
      }
    });
    pq.add(new P(1, 9));
    pq.add(new P(2, 3));
    System.out.println(pq.peek());
    LinkedList<Integer> l = new LinkedList<Integer>();
    for (int i = 0; i < 9; i++) l.add(i);
    l.remove(4);
    l.remove((Integer) 7);
    l.addFirst(-1);
    l.add(2, 77);
    l.removeLast();
    Collections.sort(l);
    System.out.println(l + " " + l.get(3) + l.indexOf(77) + l.getFirst());
    ListIterator<Integer> li = l.listIterator();
    while (li.hasNext()) {
      int x = li.next();
      if (x % 2 == 0)
        li.remove();
      else
        li.set(x * 10);
    }
    System.out.println(l);
  }
  static void misc() {
    Random r = new Random(42);
    System.out.println(r.nextInt(100) + " " + r.nextInt() + " " + r.nextInt(64) + " "
        + r.nextFloat() + " " + r.nextBoolean() + " " + r.nextDouble() + " "
        + r.nextGaussian() + " " + r.nextInt(-5, 6) + " " + new Random(-7).nextInt(1000)
        + " " + new Random(1234567890123L).nextInt(1000000));
    List<Integer> l = new ArrayList<Integer>(Arrays.asList(1, 2, 3, 4, 5, 6, 7, 8));
    Collections.shuffle(l, new Random(5));
    System.out.println(l + " " + Collections.max(l) + Collections.min(l));
    Collections.reverse(l);
    Collections.swap(l, 0, 7);
    System.out.println(l);
    Collections.sort(l, Collections.reverseOrder());
    System.out.println(l + " " + Collections.frequency(l, 3));
    Collections.rotate(l, 3);
    System.out.println(l);
    try {
      Collections.unmodifiableList(l).add(3);
    } catch (UnsupportedOperationException e) {
      System.out.println("fixed");
    }
    System.out.println(Collections.emptyList().size() + "" + Collections.nCopies(3, "ab")
        + List.of(1, 2) + Map.of("k", 1)
        + Collections.binarySearch(Arrays.asList(1, 3, 5), 3));
    List<String> names = Arrays.asList("b", "c", "a");
    Collections.sort(names);
    System.out.println(names + names.get(0));
    names.set(0, "q");
    try {
      names.add("z");
    } catch (UnsupportedOperationException e) {
      System.out.println("size");
    }
    Collections.sort(names, new Comparator<String>() {
      public int compare(String a, String b) {
        return b.compareTo(a);
      }
    });
    System.out.println(names);
  }
  public static void main(String[] args) {
    maps();
    sets();
    queues();
    misc();
  }
}
