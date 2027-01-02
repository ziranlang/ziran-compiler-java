import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Static methods and constructors are called directly: each call happens once and in order. */
public class DirectCalls {
  static int count;
  static final StringBuilder log = new StringBuilder();

  static void up() {
    count += 2;
  }

  static int next() {
    return count++;
  }

  static int note(int n) {
    log.append(n).append(' ');
    return n;
  }

  static double half(double value) {
    return value / 2;
  }

  static boolean any(boolean a, boolean b) {
    return a | b;
  }

  static int fib(int n) {
    return n < 2 ? n : fib(n - 1) + fib(n - 2);
  }

  static boolean even(int n) {
    return n == 0 || odd(n - 1);
  }

  static boolean odd(int n) {
    return n != 0 && even(n - 1);
  }

  static int sum(int... values) {
    int s = 0;
    for (int v : values) s += v;
    return s;
  }

  static <T> T orElse(T value, Supplier<T> other) {
    return value != null ? value : other.get();
  }

  static String text(Object o) {
    return "object " + o;
  }

  static String text(int n) {
    return "int " + n;
  }

  static class Point {
    static int made;
    final double x, y;

    Point(double x, double y) {
      this.x = x;
      this.y = y;
      made++;
    }

    Point(Point other) {
      this(other.x + note(7), other.y);
    }

    double length() {
      return Math.sqrt(x * x + y * y);
    }
  }

  static class Named extends Point {
    final String name;

    Named(String name, int size) {
      super(size, half(size));
      this.name = name;
    }

    @Override
    double length() {
      return super.length() + name.length();
    }
  }

  /** Nothing reads this class but its constructor. */
  static class Alone {
    static {
      log.append("Alone ");
    }
  }

  public static void main(String[] args) {
    Runnable twice = () -> up();
    twice.run();
    twice.run();
    System.out.println(count + " " + next() + " " + next() + " " + count);
    System.out.println(half(3) + " " + half('a') + " " + any(false, count > 3) + " " + fib(15));
    System.out.println(
        even(10) + " " + odd(7) + " " + sum() + " " + sum(1, 2, 3) + " " + sum(note(1), note(2)));
    System.out.println(orElse(null, () -> "other") + " " + orElse(4, () -> 5) + " " + text(3) + " "
        + text("t") + " " + text((Object) 3));
    List<Point> points = new ArrayList<>();
    points.add(new Point(3, 4));
    points.add(new Point(points.get(0)));
    points.add(new Named("four", 8));
    for (Point p : points) System.out.println(p.x + " " + p.length());
    System.out.println(new Alone() != null);
    System.out.println(Point.made + " " + log);
  }
}
