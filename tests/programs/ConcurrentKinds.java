import java.util.*;
import java.util.concurrent.*;
public class ConcurrentKinds {
  public static void main(String[] x0) throws Exception {
    ConcurrentSkipListMap<String, Integer> m = new ConcurrentSkipListMap<>();
    for (String s : "pear apple fig kiwi date".split(" "))
      m.put(s, s.length());
    for (String k : m.keySet())
      if (k.startsWith("d")) {
        m.remove("fig");
        m.put("zoo", 3);
      }
    System.out.println(m + " " + m.firstKey() + m.ceilingKey("b") + m.headMap("kiwi")
        + m.tailMap("kiwi", false) + m.descendingMap() + m.subMap("b", "l").size());
    ConcurrentNavigableMap<String, Integer> part = m.subMap("a", true, "kiwi", true);
    System.out.println(part.keySet() + " " + part.pollFirstEntry()
        + part.descendingKeySet() + m.navigableKeySet().first()
        + m.merge("zoo", 4, Integer::sum) + m.putIfAbsent("zoo", 9)
        + m.replace("zoo", 7, 1));
    try {
      m.put(null, 1);
    } catch (NullPointerException e) {
      System.out.println("npe");
    }
    try {
      m.put("a", null);
    } catch (NullPointerException e) {
      System.out.println("npe2");
    }
    ConcurrentSkipListMap<Integer, String> r =
        new ConcurrentSkipListMap<>(Comparator.reverseOrder());
    r.put(1, "a");
    r.put(5, "b");
    r.put(3, "c");
    System.out.println(r + "" + r.clone().firstEntry()
        + r.equals(Map.of(1, "a", 5, "b", 3, "c")) + r.lowerKey(3)
        + r.comparator().compare(1, 2));
    ConcurrentSkipListSet<Integer> s = new ConcurrentSkipListSet<>(List.of(5, 1, 9, 3));
    for (Integer i : s)
      if (i == 3) {
        s.remove(5);
        s.add(7);
      }
    System.out.println(s + " " + s.headSet(7) + s.tailSet(7) + s.subSet(1, 9)
        + s.pollFirst() + s.floor(8) + s.descendingSet() + s.contains(9));
    CopyOnWriteArraySet<String> c = new CopyOnWriteArraySet<>(List.of("b", "a", "b"));
    for (String e : c)
      c.add(e + e);
    System.out.println(c + " " + c.size() + c.add("a") + c.remove("a")
        + c.contains("aa") + c.equals(Set.of("b", "bb", "aa")));
    CopyOnWriteArrayList<String> l = new CopyOnWriteArrayList<>(List.of("x", "y", "x"));
    System.out.println(l.addAllAbsent(List.of("y", "z", "z")) + " " + l
        + l.indexOf("x", 1) + l.lastIndexOf("x", 1));
    LinkedTransferQueue<String> q = new LinkedTransferQueue<>();
    System.out.println(q.tryTransfer("no") + " " + q.size());
    Thread t = new Thread(() -> {
      try {
        System.out.println("got " + q.take());
        Thread.sleep(5);
        System.out.println("got " + q.take());
      } catch (InterruptedException e) {
      }
    });
    t.start();
    while (!q.hasWaitingConsumer())
      Thread.sleep(1);
    q.transfer("one");
    q.transfer("two");
    t.join();
    System.out.println(q.tryTransfer("late", 5, TimeUnit.MILLISECONDS) + " " + q.size()
        + q.getWaitingConsumerCount());
    Exchanger<String> ex = new Exchanger<>();
    Thread o = new Thread(() -> {
      try {
        String g = ex.exchange("from b");
        Thread.sleep(5);
        System.out.println("b has " + g);
      } catch (InterruptedException e) {
      }
    });
    o.start();
    System.out.println("a has " + ex.exchange("from a"));
    o.join();
    try {
      ex.exchange("x", 5, TimeUnit.MILLISECONDS);
    } catch (TimeoutException e) {
      System.out.println("timeout");
    }
    ThreadLocalRandom tr = ThreadLocalRandom.current();
    int n = tr.nextInt(5, 10);
    System.out.println(n >= 5 && n < 10);
    try {
      tr.setSeed(1);
    } catch (UnsupportedOperationException e) {
      System.out.println("uoe");
    }
    System.out.println(tr == ThreadLocalRandom.current());
  }
}
