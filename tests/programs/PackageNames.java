/** Classes of java.util by their full names, beside a class of the same name. */
public class PackageNames {
  interface Shape { double area(); }
  static class List { int size = 3; }
  static java.util.List<String> names() { java.util.List<String> out = new java.util.ArrayList<>(); out.add("b"); out.add("a"); return out; }
  static int total(java.util.Map<String, Integer> m) { int s = 0; for (java.util.Map.Entry<String, Integer> e : m.entrySet()) s += e.getValue(); return s; }
  public static void main(String[] args) throws Exception {
    java.util.List<String> n = names();
    java.util.Collections.sort(n);
    System.out.println(n + " " + new List().size);
    java.util.Map<String, Integer> m = new java.util.HashMap<>();
    m.put("x", 4);
    m.put("y", 5);
    System.out.println(total(m));
    System.out.println(java.util.Arrays.toString(new int[] {1, 2}) + java.util.Arrays.asList(3, 4));
    java.util.function.Function<Integer, Integer> f = v -> v * 2; System.out.println(f.apply(4));
    java.util.Random r = new java.util.Random(5); System.out.println(r.nextInt(100));
    System.out.println(java.lang.Math.max(3, 4) + " " + java.util.Objects.equals("a", "a"));
    System.out.println(java.util.Optional.of(4).map(v -> v + 1).get());
    java.util.Iterator<String> it = n.iterator();
    while (it.hasNext()) System.out.print(it.next() + ";");
    System.out.println();
    java.io.StringWriter w = new java.io.StringWriter(); w.write("hey"); System.out.println(w);
    try { throw new java.io.IOException("io"); } catch (java.io.IOException e) { System.out.println(e.getMessage()); }
    try { n.iterator(); java.util.List.of(1).add(2); } catch (java.lang.UnsupportedOperationException e) { System.out.println("unsupported"); }
  }
}
