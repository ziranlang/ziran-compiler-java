import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** java.util.Arrays with arrays of objects. */
public class SortedItems {
  static class Item implements Comparable<Item> {
    final String name; final float weight;
    Item(String name, float weight) { super(); this.name = name; this.weight = weight; }
    public int compareTo(Item o) { return name.compareTo(o.name); }
    public boolean equals(Object o) { return o instanceof Item && ((Item)o).name.equals(name); }
    public int hashCode() { return name.hashCode(); }
    public String toString() { return name + ":" + weight; }
  }
  static String show(CharSequence text) { return text.length() + "" + text; }
  static int find(String line) {
    int from, to;
    if ((from = line.indexOf('<')) >= 0 && (to = line.indexOf('>', from)) > from) return to - from;
    return -1;
  }
  public static void main(String[] args) {
    Item[] items = {new Item("c", 1), new Item("a", 2.5f), new Item("b", -1)};
    System.out.println(Arrays.toString(items));
    Arrays.sort(items);
    System.out.println(Arrays.toString(items));
    Arrays.sort(items, new Comparator<Item>() {
      public int compare(Item x, Item y) { return Float.compare(x.weight, y.weight); }
    });
    System.out.println(Arrays.toString(items));
    Arrays.sort(items, 1, 3, (x, y) -> y.name.compareTo(x.name));
    System.out.println(Arrays.toString(items) + " " + Arrays.hashCode(items));
    Arrays.sort(items, Collections.reverseOrder());
    System.out.println(Arrays.toString(items));
    Arrays.sort(items);
    System.out.println(Arrays.binarySearch(items, new Item("b", 0)) + " " + Arrays.binarySearch(items, new Item("bb", 0)));
    Item[] more = Arrays.copyOf(items, 4);
    System.out.println(Arrays.toString(more) + " " + Arrays.equals(more, items) + " " + Arrays.equals(items, Arrays.copyOf(items, 3)));
    Arrays.fill(more, items[0]);
    System.out.println(Arrays.toString(more) + Arrays.toString(Arrays.copyOfRange(items, 1, 3)));
    System.out.println(Arrays.toString(new float[] {1, 2.5f, -0f, 1e10f, Float.NaN}));
    System.out.println(Arrays.toString(new double[] {1, 2.5, 1e-5}) + Arrays.toString(new int[] {3, 4}));
    System.out.println(Arrays.toString(new String[] {"x", null}));
    System.out.println(Arrays.toString(new boolean[2]) + Arrays.toString(new char[] {'a'}));
    String[] words = {"pear", "Fig", "apple"};
    Arrays.sort(words, String.CASE_INSENSITIVE_ORDER);
    System.out.println(Arrays.toString(words));
    Arrays.sort(words, (x, y) -> x.length() - y.length());
    System.out.println(Arrays.toString(words));
    List<Item> list = new ArrayList<Item>(Arrays.asList(items));
    System.out.println(list + " " + find("a<bc>") + find("x"));
    StringBuilder text = new StringBuilder("abc");
    CharSequence same = text;
    System.out.println(show(text) + show("xy") + show(same));
  }
}
