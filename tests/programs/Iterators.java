import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;

public class Iterators {
  static class Two implements Iterator<String> {
    int n;

    public boolean hasNext() {
      return n < 2;
    }

    public String next() {
      return "t" + n++;
    }
  }

  static class Loud extends Two {
    @Override
    public void forEachRemaining(Consumer<? super String> action) {
      System.out.println("loud");
      super.forEachRemaining(action);
    }
  }

  static class Bag<T> implements Iterable<T> {
    final List<T> items = new ArrayList<T>();

    public Iterator<T> iterator() {
      return items.iterator();
    }
  }

  static int letters(Iterable<String> all) {
    int count = 0;
    for (String one : all) {
      count += one.length();
    }
    return count;
  }

  public static void main(String[] args) {
    Bag<String> bag = new Bag<String>();
    bag.items.add("ab");
    bag.items.add("c");
    bag.forEach(x -> System.out.println("bag " + x));
    System.out.println(letters(bag) + " " + letters(bag.items) + " " + letters(() -> new Two()));
    Iterable<String> anonymous = new Iterable<String>() {
      public Iterator<String> iterator() {
        return new Two();
      }
    };
    for (String one : anonymous) {
      System.out.println("anonymous " + one);
    }
    new Two().forEachRemaining(x -> System.out.println(x));
    Iterator<String> loud = new Loud();
    loud.forEachRemaining(x -> System.out.println(x));
    List<String> list = new ArrayList<String>();
    list.add("a");
    list.add("b");
    list.forEach(x -> System.out.println(x));
    Iterator<String> rest = list.iterator();
    rest.next();
    rest.forEachRemaining(x -> System.out.println("rest " + x));
    try {
      list.iterator().forEachRemaining(null);
    } catch (NullPointerException e) {
      System.out.println("null");
    }
  }
}
