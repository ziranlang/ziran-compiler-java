import java.util.*;
public class AbstractLists {
  static class L extends AbstractList<Integer> {
    int n;
    L(int n) {
      this.n = n;
    }
    public Integer get(int i) {
      if (i < 0 || i >= n)
        throw new IndexOutOfBoundsException("i" + i);
      return i * i;
    }
    public int size() {
      return n;
    }
  }
  static class C extends AbstractCollection<String> {
    public Iterator<String> iterator() {
      return List.of("x", "y").iterator();
    }
    public int size() {
      return 2;
    }
  }
  static class G extends AbstractList<String> {
    ArrayList<String> in = new ArrayList<>();
    public String get(int i) {
      return in.get(i);
    }
    public int size() {
      return in.size();
    }
    public void add(int i, String s) {
      in.add(i, s);
      modCount++;
    }
    public String remove(int i) {
      modCount++;
      return in.remove(i);
    }
    public String set(int i, String s) {
      return in.set(i, s);
    }
  }
  static class Q extends AbstractQueue<Integer> {
    ArrayDeque<Integer> d = new ArrayDeque<>();
    public boolean offer(Integer i) {
      return d.offer(i);
    }
    public Integer poll() {
      return d.poll();
    }
    public Integer peek() {
      return d.peek();
    }
    public Iterator<Integer> iterator() {
      return d.iterator();
    }
    public int size() {
      return d.size();
    }
  }
  static class SL extends AbstractSequentialList<String> {
    LinkedList<String> l = new LinkedList<>(List.of("p", "q", "r"));
    public ListIterator<String> listIterator(int i) {
      return l.listIterator(i);
    }
    public int size() {
      return l.size();
    }
  }
  public static void main(String[] a) {
    L l = new L(5);
    System.out.println(l + " " + l.contains(9) + l.indexOf(16) + l.lastIndexOf(4)
        + l.subList(1, 3) + l.hashCode() + l.equals(List.of(0, 1, 4, 9, 16))
        + l.stream().mapToInt(x -> x).sum() + Arrays.toString(l.toArray()));
    try {
      l.add(3);
    } catch (UnsupportedOperationException e) {
      System.out.println(e);
    }
    for (int x : l)
      System.out.print(x + ",");
    ListIterator<Integer> it = l.listIterator(5);
    while (it.hasPrevious())
      System.out.print(it.previous() + ";");
    System.out.println();
    C c = new C();
    System.out.println(c + " " + c.contains("y") + c.isEmpty() + c.toArray().length
        + c.stream().count() + c.containsAll(List.of("x")));
    try {
      c.add("z");
    } catch (UnsupportedOperationException e) {
      System.out.println(e);
    }
    G g = new G();
    g.add("b");
    g.add(0, "a");
    g.addAll(List.of("d", "c"));
    Collections.sort(g);
    System.out.println(g + " " + g.remove("b") + g.remove(0) + g);
    g.subList(0, 1).clear();
    System.out.println(g);
    g.clear();
    System.out.println(g.isEmpty());
    Q q = new Q();
    q.add(4);
    q.offer(5);
    System.out.println(q + " " + q.element() + q.remove() + q.size());
    q.clear();
    try {
      q.remove();
    } catch (NoSuchElementException e) {
      System.out.println(e);
    }
    SL s = new SL();
    s.add("z");
    s.add(0, "o");
    System.out.println(s + s.get(2) + s.remove(1) + s.set(0, "k") + s + s.indexOf("z"));
  }
}
