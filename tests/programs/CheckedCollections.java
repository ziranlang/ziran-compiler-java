import java.security.*;
import java.util.*;
public class CheckedCollections {
  static String hex(byte[] b) {
    StringBuilder s = new StringBuilder();
    for (byte x : b)
      s.append(String.format("%02x", x));
    return s.toString();
  }
  static void t(Runnable r) {
    try {
      r.run();
    } catch (RuntimeException e) {
      System.out.println(e);
    }
  }
  public static void main(String[] a) throws Exception {
    for (String n : new String[] {
             "MD5", "SHA-1", "SHA1", "sha-224", "SHA-256", "SHA-384", "SHA-512"}) {
      MessageDigest d = MessageDigest.getInstance(n);
      System.out.println(d.getAlgorithm() + " " + d.getDigestLength() + " "
          + hex(d.digest()) + " " + hex(d.digest("abc".getBytes("UTF-8"))));
      byte[] big = new byte[300];
      for (int i = 0; i < 300; i++)
        big[i] = (byte) (i * 7);
      d.update(big, 3, 200);
      d.update(big);
      d.update((byte) 9);
      System.out.print(d);
      System.out.println(hex(d.digest()) + d);
    }
    try {
      MessageDigest.getInstance("MD9");
    } catch (NoSuchAlgorithmException e) {
      System.out.println(e + " " + (e instanceof GeneralSecurityException));
    }
    System.out.println(MessageDigest.isEqual(new byte[] {1}, new byte[] {1}) + ""
        + MessageDigest.isEqual(new byte[] {1}, new byte[] {2}));
    System.out.println(UUID.nameUUIDFromBytes("hello".getBytes()) + " "
        + new UUID(1L << 60 | 5, -7L) + " "
        + UUID.fromString("123e4567-e89b-12d3-a456-426614174000")
            .getMostSignificantBits());
    UUID time = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
    System.out.println(time.timestamp() + " " + time.clockSequence() + " " + time.node()
        + " " + time.getLeastSignificantBits());
    t(() -> UUID.randomUUID().timestamp());
    SortedSet<String> set =
        Collections.unmodifiableSortedSet(new TreeSet<>(List.of("b", "a", "c")));
    System.out.println(set + set.first() + set.headSet("c") + set.reversed());
    t(() -> set.add("x"));
    t(() -> set.headSet("c").clear());
    NavigableMap<Integer, String> map = Collections.unmodifiableNavigableMap(
        new TreeMap<>(Map.of(1, "a", 5, "e", 9, "i")));
    System.out.println(map.floorEntry(6) + " " + map.higherKey(5) + map.descendingMap()
        + map.headMap(5, true) + map.navigableKeySet() + map.firstEntry());
    t(() -> map.pollFirstEntry());
    t(() -> map.firstEntry().setValue("q"));
    SequencedCollection<Integer> seq =
        Collections.unmodifiableSequencedCollection(new ArrayList<>(List.of(1, 2, 3)));
    System.out.println(seq.reversed() + "" + seq.getLast());
    t(() -> seq.removeFirst());
    List raw = Collections.checkedList(new ArrayList<>(List.of("a")), String.class);
    raw.add("b");
    t(() -> raw.add(5));
    t(() -> raw.addAll(List.of("q", 7)));
    System.out.println(raw);
    t(() -> raw.set(0, 1.5));
    t(() -> raw.listIterator().add('c'));
    Map m = Collections.checkedMap(new HashMap<>(), String.class, Integer.class);
    m.put("a", 1);
    t(() -> m.put(1, 1));
    t(() -> m.put("b", "b"));
    t(() -> ((Map.Entry) m.entrySet().iterator().next()).setValue("x"));
    System.out.println(m + " " + m.get("a") + m.containsKey("a"));
    Set<Integer> c = Collections.checkedNavigableSet(new TreeSet<>(), Integer.class);
    c.add(4);
    System.out.println(c);
    Queue<String> lifo = Collections.asLifoQueue(new ArrayDeque<>());
    lifo.add("1");
    lifo.offer("2");
    System.out.println(lifo + lifo.peek() + lifo.poll() + lifo.remove() + lifo.poll());
    t(() -> lifo.remove());
    Set<String> seen = Collections.newSetFromMap(new LinkedHashMap<>());
    System.out.println(seen.add("x") + "" + seen.add("x") + seen.add("y") + seen
        + seen.remove("x") + seen.size() + seen.contains("y"));
    t(() -> Collections.newSetFromMap(new HashMap<>(Map.of("k", true))));
    SequencedSet<String> order =
        Collections.newSequencedSetFromMap(new LinkedHashMap<>());
    order.add("p");
    order.addFirst("o");
    System.out.println(order + "" + order.reversed() + order.removeLast() + order);
  }
}
