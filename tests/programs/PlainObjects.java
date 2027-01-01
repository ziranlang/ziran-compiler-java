import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Objects without own toString, hashCode or equals, and texts that are null. */
public class PlainObjects {
  static class Plain {
    String name;

    boolean same(Object other) {
      return equals(other) && hashCode() == other.hashCode() && toString().equals("" + other);
    }

    Plain self() {
      return this;
    }
  }

  static class Box<T> {
    T value;
  }

  static class Worker implements Runnable, Supplier<String> {
    @Override
    public void run() {
      System.out.println("worker");
    }

    @Override
    public String get() {
      return "got";
    }
  }

  static class Base {
    final int start;

    Base(int start) {
      this.start = start;
    }

    Base(int a, int b) {
      this(a + b);
    }
  }

  class Inner extends Base {
    final long end;

    Inner(int start) {
      super(start, 1);
      end = start + 10;
    }
  }

  static String none() {
    return null;
  }

  public static void main(String[] args) {
    Plain plain = new Plain();
    String text = plain.toString();
    System.out.println(text.startsWith("PlainObjects$Plain@") + " " + plain.same(plain) + plain.same(new Plain()));
    System.out.println(text.equals("PlainObjects$Plain@" + Integer.toHexString(System.identityHashCode(plain))));

    String empty = null;
    Box<String> box = new Box<>();
    System.out.println(empty + true + none() + 1 + plain.name + plain.self().name);
    System.out.println((plain.name + none()) + (1 + box.value) + (box.value + 'c') + (box.value + null));
    empty += 2.5f;
    System.out.println(empty + (plain.name += none()));

    Runnable lambda = () -> System.out.println("lambda");
    List<Object> objects = new ArrayList<>(List.of(lambda, new Worker()));
    List<Runnable> work = new ArrayList<>();
    for (Object object : objects) {
      work.add((Runnable) object);
      System.out.println((object instanceof Runnable) + " " + (object instanceof Worker));
    }
    for (Runnable one : work) {
      one.run();
    }
    System.out.println(((Worker) work.get(1)).get() + work.contains(lambda));

    Inner inner = new PlainObjects().new Inner(4);
    System.out.println(inner.start + " " + inner.end);
  }
}
