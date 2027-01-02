import java.util.*;
import java.util.concurrent.*;
class ReversedViews {
    enum En { A }
    static class Mine extends ArrayList<String> {}
    static class Ser implements java.io.Serializable {}
    static void s(Object... o) {
        StringBuilder b = new StringBuilder();
        for (Object x : o)
            b.append(x instanceof java.io.Serializable ? 1 : 0);
        System.out.println(b);
    }
    static void t(Deque<Integer> d) {
        for (int i = 0; i < 5; i++)
            d.add(i);
        Deque<Integer> r = d.reversed();
        System.out.println(
            r + " " + r.peekFirst() + r.peekLast() + r.size() + r.contains(3));
        r.addFirst(9);
        r.addLast(8);
        r.remove(3);
        r.push(7);
        System.out.println(d + " " + r + " " + r.pop() + r.pollLast() + r.getFirst()
            + r.getLast() + " " + (r.reversed() == d) + " " + d);
        Iterator<Integer> i = r.iterator();
        i.next();
        i.remove();
        System.out.println(d);
        SequencedCollection<Integer> q = d;
        System.out.println(q.reversed() + " " + q.getFirst() + q.getLast());
        r.clear();
        System.out.println(d.isEmpty() + " " + (d instanceof SequencedCollection));
        try {
            r.removeFirst();
        } catch (NoSuchElementException e) {
            System.out.println("none");
        }
    }
    public static void main(String[] a) {
        t(new ArrayDeque<>());
        t(new LinkedList<>());
        t(new LinkedBlockingDeque<>());
        t(new ConcurrentLinkedDeque<>());
        LinkedList<String> l = new LinkedList<>(List.of("a", "b", "c", "d"));
        LinkedList<String> r = l.reversed();
        System.out.println(r.get(0) + r.indexOf("b") + r);
        r.add(1, "x");
        r.set(0, "y");
        r.add("z");
        System.out.println(l + " " + r.remove(2) + l);
        r.sort(null);
        System.out.println(l + " " + r);
        ListIterator<String> i = r.listIterator(2);
        i.next();
        i.set("Q");
        System.out.println(l);
        r.replaceAll(s -> s + s);
        System.out.println(
            l + " " + r.subList(1, 3) + r.hashCode() + r.equals(new ArrayList<>(r)));
        s("x", 1, 2L, 'c', true, new int[0], new Object(), En.A, new Mine(), new Ser(),
            new ReversedViews(), new ArrayList<>(), new Exception(),
            new StringBuilder(), Locale.US, new HashMap<>(), new ConcurrentHashMap<>(),
            new Random(), new StringJoiner(","), Optional.empty(), List.of(1),
            Collections.emptyList(), Arrays.asList(1), new Object[0],
            java.time.LocalDate.now(), java.time.DayOfWeek.MONDAY,
            new java.math.BigInteger("1"), java.util.regex.Pattern.compile("a"),
            new Scanner(""), new Thread(), (Runnable) () -> {}, null);
    }
}
