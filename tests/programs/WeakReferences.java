import java.lang.ref.*;
import java.util.*;
public class WeakReferences {
  static WeakReference<int[]> make(ReferenceQueue<int[]> q) {
    return new WeakReference<>(new int[] {1, 2}, q);
  }
  static void fill(Map<Object, String> m) {
    for (int i = 0; i < 50; i++)
      m.put(new int[5], "gone");
  }
  static void dispose() {
    System.gc();
    Runtime.getRuntime().gc();
  }
  public static void main(String[] a) throws Exception {
    ReferenceQueue<int[]> q = new ReferenceQueue<>();
    WeakReference<int[]> w = make(q);
    Object strong = new Object();
    WeakReference<Object> s = new WeakReference<>(strong);
    for (int i = 0; i < 20 && w.get() != null; i++) {
      dispose();
      Thread.sleep(5);
    }
    System.out.println((w.get() == null) + " " + (s.get() == strong) + " "
        + (q.remove(1000) == w) + " " + (q.poll() == null));
    SoftReference<String> soft = new SoftReference<>("text");
    System.out.println(soft.get() + soft.refersTo("x"));
    soft.clear();
    System.out.println(soft.get());
    WeakHashMap<Object, String> m = new WeakHashMap<>();
    Object k = new Object();
    m.put(k, "kept");
    fill(m);
    for (int i = 0; i < 20 && m.size() > 1; i++) {
      dispose();
      Thread.sleep(5);
    }
    System.out.println(m.size() + m.get(k));
    Cleaner c = Cleaner.create();
    Cleaner.Cleanable cl = c.register(strong, () -> System.out.println("cleaned"));
    cl.clean();
    cl.clean();
    PhantomReference<Object> p = new PhantomReference<>(strong, new ReferenceQueue<>());
    System.out.println(p.get() + " " + p.enqueue() + p.isEnqueued() + p.enqueue());
    System.runFinalization();
    System.out.println(s.enqueue());
  }
}
