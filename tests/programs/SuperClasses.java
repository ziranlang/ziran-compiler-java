import java.util.*;
class SuperClasses {
    static class My extends ArrayList<String> {}
    static class Er extends IllegalStateException {}
    static class Mp extends TreeMap<String, String> implements Runnable {
        public void run() {
        }
    }
    static void t(Class<?> c) {
        StringBuilder b = new StringBuilder(c.getName());
        for (Class<?> s = c.getSuperclass(); s != null; s = s.getSuperclass())
            b.append(" ").append(s.getName());
        System.out.println(b + " " + Collection.class.isAssignableFrom(c)
            + java.io.Serializable.class.isAssignableFrom(c)
            + Number.class.isAssignableFrom(c)
            + RuntimeException.class.isAssignableFrom(c)
            + Comparable.class.isAssignableFrom(c) + Map.class.isAssignableFrom(c)
            + Runnable.class.isAssignableFrom(c));
    }
    public static void main(String[] a) {
        t(My.class);
        t(Er.class);
        t(Mp.class);
        t(Integer.class);
        t(String.class);
        t(java.util.regex.Pattern.class);
        t(java.time.LocalDate.class);
        t(ArrayDeque.class);
        t(java.math.BigInteger.class);
        t(java.util.concurrent.atomic.AtomicInteger.class);
        t(java.io.FileNotFoundException.class);
        t(new My().getClass());
        t(new Er().getClass());
        t(List.class);
        t(int.class);
        t(Object.class);
        t(java.text.DecimalFormat.class);
        t(Thread.class);
        t(int[].class);
    }
}
