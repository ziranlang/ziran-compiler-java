import java.io.*;
import java.util.*;
import java.util.Properties;
import java.util.random.RandomGenerator;
public class SmallCollections {
  static class Ev extends EventObject {
    Ev(Object o) {
      super(o);
    }
  }
  static class Obs extends Observable {
    void go(Object v) {
      setChanged();
      notifyObservers(v);
    }
  }
  static String show(Properties p) {
    return p + " " + p.size() + p.getProperty("a", "-")
        + p.stringPropertyNames().size();
  }
  public static void main(String[] args) throws Exception {
    System.out.println(new Ev("src") + " " + new Ev(5).getSource());
    Obs o = new Obs();
    o.addObserver((from, v) -> System.out.println("first " + v));
    Observer two = new Observer() {
      public void update(Observable from, Object v) {
        System.out.println("two " + v + (from == o));
      }
    };
    o.addObserver(two);
    o.addObserver(two);
    o.go(5);
    o.deleteObserver(two);
    o.go("x");
    System.out.println(o.countObservers() + " " + o.hasChanged());
    Dictionary<String, Integer> d = new Hashtable<>();
    d.put("one", 1);
    d.put("two", 2);
    System.out.println(d + " " + d.get("one") + d.size());
    for (Enumeration<String> e = d.keys(); e.hasMoreElements();)
      System.out.print(e.nextElement() + " ");
    System.out.println();
    Properties p = new Properties();
    p.load(new StringReader(
        "# a comment\n a = 1 \nb:two words\\\n   go on\nc\\ d=e\\u0041\\t!\nempty\n! "
        + "x\nlast   value with = sign\r\npath=C:\\\\x\r\n\r\n k\\=1 = v"));
    System.out.println(show(p));
    for (String k : new TreeSet<>(p.stringPropertyNames()))
      System.out.println("[" + k + "]=[" + p.getProperty(k) + "]");
    Properties q = new Properties(p);
    q.setProperty("a", "own");
    q.setProperty("z z", " \u00e9 x=\n");
    System.out.println(q.getProperty("a") + q.getProperty("empty")
        + q.getProperty("none") + q.size() + q.containsKey("empty"));
    StringWriter w = new StringWriter();
    q.store(w, "my file\nline two");
    String[] lines = w.toString().split("\n");
    for (String l : lines)
      if (!l.startsWith("#") || l.contains("my") || l.contains("two"))
        System.out.println(l);
    ByteArrayOutputStream b = new ByteArrayOutputStream();
    q.store(b, null);
    String t = b.toString("ISO-8859-1");
    System.out.println(t.substring(t.indexOf('\n') + 1));
    b.reset();
    q.storeToXML(b, "c & d");
    System.out.println(b.toString("UTF-8"));
    Properties r = new Properties();
    r.loadFromXML(new ByteArrayInputStream(b.toByteArray()));
    System.out.println(
        r.equals(q) + " " + r.hashCode() + (r.hashCode() == q.hashCode()));
    StringWriter lw = new StringWriter();
    PrintWriter pw = new PrintWriter(lw);
    r.setProperty("long", "0123456789012345678901234567890123456789012345");
    r.list(pw);
    pw.flush();
    System.out.println(lw);
    for (Enumeration<?> e = q.propertyNames(); e.hasMoreElements();)
      System.out.print(e.nextElement() + ";");
    System.out.println();
    IdentityHashMap<Object, String> id = new IdentityHashMap<>();
    Object k1 = new ArrayList<String>(), k2 = new ArrayList<String>();
    id.put(k1, "a");
    id.put(k2, "b");
    id.put(k1, "c");
    System.out.println(id.size() + id.get(k1) + id.get(new ArrayList<String>())
        + id.containsKey(k2) + id.remove(k2) + id);
    Set<Object> ids = Collections.newSetFromMap(new IdentityHashMap<>());
    ids.add(k1);
    ids.add(k2);
    ids.add(k1);
    System.out.println(ids.size());
    WeakHashMap<String, Integer> we = new WeakHashMap<>();
    for (String s : ("the quick brown fox jumps over lazy dogs and runs away from all "
                     + "other animals here").split(" "))
      we.merge(s, 1, Integer::sum);
    System.out.println(we + " " + we.size());
    we.remove("fox");
    we.entrySet().removeIf(e -> e.getKey().length() == 4);
    System.out.println(we.keySet() + "" + we.containsKey("dogs"));
    SplittableRandom sr = new SplittableRandom(42);
    System.out.println(sr.nextInt() + " " + sr.nextInt(100) + " " + sr.nextInt(5, 9)
        + " " + sr.nextLong() + " " + sr.nextDouble() + " " + sr.nextBoolean() + " "
        + sr.nextLong(1000) + " " + sr.nextLong(-5, 900000000000L));
    SplittableRandom s2 = sr.split();
    System.out.println(
        s2.nextInt() + " " + s2.nextDouble(3.5) + " " + s2.nextDouble(1, 2));
    byte[] by = new byte[11];
    s2.nextBytes(by);
    System.out.println(Arrays.toString(by));
    RandomGenerator g = new Random(5);
    System.out.println(g.nextInt(10) + " " + g.nextDouble() + " " + g.nextInt(3, 8)
        + " " + g.nextGaussian());
    System.out.println((new ArrayList<String>() instanceof RandomAccess) + " "
        + ((Object) new LinkedList<String>() instanceof RandomAccess)
        + (Arrays.asList(1) instanceof RandomAccess)
        + (List.of(1, 2) instanceof RandomAccess));
  }
}
