import java.util.*;
interface SizedShape { int area(); }
class SizedBox implements SizedShape { int s; SizedBox(int s) { this.s = s; } public int area() { return s * s; } }
class NamedRecord { static int record(String a) { return a.length(); } static String record(int b) { return "r" + b; } }
/** Overloads that differ in the bound of a type parameter, and members called "record". */
public class BoundedOverloads {
  static <T> String show(T t) { return "any"; }
  static <T extends SizedShape> String show(T t) { return "shape " + t.area(); }
  static <T extends Comparable<T>> T most(T a, T b) { return a.compareTo(b) > 0 ? a : b; }
  static <E extends SizedShape> E first(List<E> list) { return list.get(0); }
  static int record = 5;
  static int record(int a) { return a + record; }
  public static void main(String[] args) {
    System.out.println(show(new SizedBox(3)) + show("x") + show(4) + show(new int[2]));
    System.out.println(most("a", "b") + most(3, 2));
    List<SizedBox> boxes = new ArrayList<>(); boxes.add(new SizedBox(5)); System.out.println(first(boxes).area());
    System.out.println(record(3) + NamedRecord.record("four") + NamedRecord.record(2));
    record = 8; System.out.println(record);
    record(1);
    record++; System.out.println(record);
  }
}
