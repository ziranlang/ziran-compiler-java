import java.util.*;
class EnumKinds {
    enum Co {
        R,
        G {
            int v() {
                return 2;
            }
        };
        int v() {
            return 1;
        }
    }
    record P(int x) {
    }
    interface I {}
    enum K implements I { Z }
    public static void main(String[] a) {
        Object o = Co.G, p = new P(3), k = K.Z, m = java.time.Month.MAY,
               u = java.util.concurrent.TimeUnit.DAYS, r = java.math.RoundingMode.UP;
        for (Object x : new Object[] {o, p, k, m, u, r, "s", 1}) {
            System.out.println((x instanceof Enum) + " " + (x instanceof Record) + " "
                + (x instanceof Comparable) + " " + (x instanceof java.io.Serializable)
                + " " + Enum.class.isInstance(x) + " " + Record.class.isInstance(x));
            if (x instanceof Enum<?> e)
                System.out.println(
                    e.name() + e.ordinal() + e.getDeclaringClass().getName());
        }
        Enum<?> e = (Enum<?>) o;
        Record q = (Record) p;
        System.out.println(e.name() + " " + q + " " + o.getClass().getName() + " "
            + ((Enum<?>) o).getDeclaringClass() + " " + Co.R.compareTo(Co.G));
        try {
            Enum<?> z = (Enum<?>) p;
            System.out.println("no");
        } catch (ClassCastException z) {
            System.out.println("cast");
        }
    }
}
