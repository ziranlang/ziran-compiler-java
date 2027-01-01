import java.util.*;
class NullValues {
  static class P {
    String n;
    P next;
    int k = 3;
    String name() {
      return n;
    }
  }
  static String find(int i) {
    return i > 1 ? "x" : null;
  }
  static Integer box(int i) {
    return i > 1 ? i : null;
  }
  public static void main(String[] a) {
    String s = null;
    for (int i = 0; i < 3; i++)
      if (i == 2)
        s = "abc";
    System.out.println(s.length());
    P p = null;
    for (int i = 0; i < 3; i++)
      if (i == 2)
        p = new P();
    System.out.println(p.k);
    p.next = null;
    if (p.next == null)
      p.next = new P();
    System.out.println(p.next.k);
    int[] q = null;
    if (a.length == 0)
      q = new int[] {1, 2};
    System.out.println(q.length + q[1]);
    List<String> l = null;
    if (a.length == 0)
      l = new ArrayList<>();
    l.add("z");
    System.out.println(l.get(0).length());
    p.n = "name";
    System.out.println(p.name().length() + p.n.length());
    String f = find(2);
    System.out.println(f.length());
    System.out.println(find(2).toUpperCase());
    String g = find(1);
    System.out.println(g == null);
    Integer b = null;
    if (a.length == 0)
      b = 4;
    System.out.println(b + 1);
    Integer c = box(3);
    System.out.println(c * 2);
    int d = box(5);
    System.out.println(d);
    Map<String, Integer> m = new HashMap<>();
    m.put("a", 1);
    m.put("a", m.get("a") + 1);
    int v = m.get("a");
    System.out.println(v);
    String t = null;
    try {
      t.length();
    } catch (NullPointerException x) {
      System.out.println("npe");
    }
    P w = null;
    try {
      System.out.println(w.k);
    } catch (NullPointerException x) {
      System.out.println("npe2");
    }
    String[] ar = new String[2];
    System.out.println(ar[0] == null);
    ar[1] = "q";
    System.out.println(ar[1].length());
    String u;
    if (a.length == 0)
      u = "u";
    else
      u = null;
    System.out.println(u.length());
    StringBuilder sb = null;
    if (v == 2)
      sb = new StringBuilder("k");
    sb.append(1);
    System.out.println(sb);
  }
}
