/** The value of a compound assignment is worked out before its operator. */
public class CompoundValues {
  public static void main(String[] a) {
    int n = 10, p = 7, q = 2; float f = 2.5f; double d = 3; long l = 20; boolean b = true; byte y = 3; Integer box = 4; String s = "";
    n -= p - q; System.out.println(n);
    f *= p + q; System.out.println(f);
    d *= p + q; System.out.println(d);
    l -= p - q; System.out.println(l);
    l /= p - q; System.out.println(l);
    n <<= q - 1; System.out.println(n);
    y += p > q ? 1 : 2; System.out.println(y);
    n += f > 100 ? 1 : 5; System.out.println(n);
    f += p > q ? 1 : 2; System.out.println(f);
    d += p > q ? 1 : 2; System.out.println(d);
    b &= p > q || q > p; System.out.println(b);
    b ^= p > q ? true : false; System.out.println(b);
    box += p < q ? 1 : 9; System.out.println(box);
    l |= p > q ? 64 : 9; System.out.println(l);
    s += p > q ? "yes" : "no"; System.out.println(s);
    n *= p > q ? 3 : 9; System.out.println(n);
    n %= q = 4; System.out.println(n + " " + q);
  }
}
