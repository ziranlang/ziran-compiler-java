import java.util.*;
class Printing {
  static class P {
    public String toString() {
      return "P!";
    }
  }
  public static void main(String[] a) {
    System.out.print("a");
    System.out.print(1);
    System.out.print('c');
    System.out.print(1.5f);
    System.out.print(2.0);
    System.out.print(true);
    System.out.print(5L);
    String n = null;
    System.out.print(n);
    System.out.print(new P());
    Object o = null;
    System.out.print(o);
    System.out.println();
    System.out.printf("%d %.2f %s%n", 3, 1.234f, "x");
    System.out.print(String.format("%05d|", 42));
    System.out.printf("plain%n");
    System.out.format("%s-%s\n", "a", 7);
    List<Integer> l = new ArrayList<>(List.of(1, 2));
    System.out.print(l);
    System.out.print("\n");
    for (int i = 0; i < 3; i++) System.out.print(i + " ");
    System.out.println();
    System.out.flush();
    System.err.println("to err");
    System.err.print("e");
    System.err.printf("%d\n", 1);
    char c = 'z';
    c++;
    System.out.print(c);
    Integer b = 7;
    System.out.print(b);
    System.out.println("é€");
  }
}
