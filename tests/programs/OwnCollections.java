import java.util.*;
import java.util.function.*;
public class OwnCollections {
  static class L implements Collection<Object> {
    ArrayList<Object> in = new ArrayList<>(List.of("a", 2));
    public int size() {
      return in.size();
    }
    public boolean isEmpty() {
      return in.isEmpty();
    }
    public boolean contains(Object o) {
      return in.contains(o);
    }
    public Iterator<Object> iterator() {
      return in.iterator();
    }
    public Object[] toArray() {
      return in.toArray();
    }
    public <T> T[] toArray(T[] a) {
      return in.toArray(a);
    }
    public boolean add(Object o) {
      return in.add(o);
    }
    public boolean remove(Object o) {
      return in.remove(o);
    }
    public boolean containsAll(Collection<?> c) {
      return in.containsAll(c);
    }
    public boolean addAll(Collection<?> c) {
      return in.addAll(c);
    }
    public boolean removeAll(Collection<?> c) {
      return in.removeAll(c);
    }
    public boolean retainAll(Collection<?> c) {
      return in.retainAll(c);
    }
    public void clear() {
      in.clear();
    }
  }
  static class I implements Iterator<Integer> {
    int n = 3;
    public boolean hasNext() {
      return n > 0;
    }
    public Integer next() {
      return n--;
    }
  }
  static class R implements Iterable<Integer> {
    public Iterator<Integer> iterator() {
      return new I();
    }
  }
  public static void main(String[] a) {
    L l = new L();
    l.add(5);
    System.out.println(
        l.stream().count() + " " + l.removeIf(x -> x.equals(2)) + l.size());
    l.forEach(System.out::println);
    Collection<Object> c = l;
    System.out.println(new ArrayList<>(c) + " " + c.contains("a"));
    new R().forEach(x -> System.out.print(x));
    for (int i : new R())
      System.out.print(i);
    new I().forEachRemaining(x -> System.out.print(x));
    System.out.println();
    try {
      new I().remove();
    } catch (UnsupportedOperationException e) {
      System.out.println(e);
    }
    List<Object> copy = new ArrayList<>();
    copy.addAll(l);
    Collections.addAll(copy, 7, 8);
    System.out.println(
        copy + " " + Collections.frequency(l, "a") + Collections.max(List.of(3, 9, 2)));
  }
}
