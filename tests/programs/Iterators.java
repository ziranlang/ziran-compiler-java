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

  public static void main(String[] args) {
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
