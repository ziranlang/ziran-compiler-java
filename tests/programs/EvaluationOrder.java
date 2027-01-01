public class EvaluationOrder {
  interface R {
    void run();
  }
  static void t(R r) {
    try {
      r.run();
      System.out.println("ok");
    } catch (RuntimeException e) {
      System.out.println(e instanceof NullPointerException ? e.getClass() : e);
    }
  }
  static int z = 0;
  static int next() {
    return z++;
  }
  static int[] arr(int n) {
    System.out.print("arr ");
    return new int[n];
  }
  static int ix(int i) {
    System.out.print("ix ");
    return i;
  }
  static int val(int v) {
    System.out.print("val ");
    return v;
  }
  static EvaluationOrder self(EvaluationOrder o) {
    System.out.print("self ");
    return o;
  }
  int f = 5;
  double d = 1.5;
  byte b = 127;
  String s = "q";
  int[][] g = {{1, 2}, {3}};
  float x = 1.5f;
  long l = 9007199254740993L;
  Integer box = 7;
  static final int[] TABLE;
  static {
    TABLE = new int[4];
    for (int i = 0; i < TABLE.length; i++)
      TABLE[i] = i * i;
  }
  public static void main(String[] a) {
    StringBuilder sb = new StringBuilder("abc");
    t(() -> sb.charAt(3));
    t(() -> sb.setCharAt(-1, 'x'));
    t(() -> sb.deleteCharAt(7));
    t(() -> sb.substring(2, 1));
    t(() -> sb.insert(9, "x"));
    t(() -> sb.delete(5, 6));
    t(() -> sb.replace(4, 5, ""));
    t(() -> sb.setLength(-1));
    t(() -> "abc".substring(4));
    t(() -> "abc".substring(2, 1));
    t(() -> "abc".charAt(-1));
    t(() -> ((CharSequence) "abc").subSequence(1, 9));
    t(() -> ((CharSequence) "abc").charAt(9));
    t(() -> System.out.print(1 / z));
    t(() -> {
      int q = 5;
      q %= z;
    });
    t(() -> {
      Object[] o = new Integer[1];
      o[0] = "s";
    });
    t(() -> {
      Number[] o = new Long[1];
      o[0] = 1;
    });
    EvaluationOrder o = new EvaluationOrder();
    arr(3)[ix(1)] = val(4);
    System.out.println();
    t(() -> { arr(1)[ix(1)] = val(4); });
    System.out.println(
        arr(3)[ix(2)]++ + " " + ++arr(3)[ix(0)] + " " + (arr(2)[ix(0)] += val(7)));
    self(o).f++;
    self(o).f += val(3);
    self(o).d += 2;
    self(o).b += 2;
    self(o).s += val(1);
    self(o).x *= 1.1;
    System.out.println(o.f + " " + o.d + " " + o.b + " " + o.s + " " + o.x + " "
        + self(o).f-- + " " + --self(o).f + " " + self(o).d++ + " " + self(o).x-- + " "
        + o.x + " " + self(o).l++ + " " + o.l + " " + self(o).box++ + " " + o.box);
    int i = 0;
    int[] n = {5, 6, 7};
    n[i] = i = 2;
    System.out.println(n[0] + " " + i);
    i = 0;
    n[i++] = n[i++] + 10;
    System.out.println(n[0] + " " + i);
    i = 0;
    n[i] += i = 2;
    System.out.println(n[0]);
    n[n[1] - 5] = 9;
    System.out.println(n[1]);
    o.g[1][0] += 4;
    o.g[0][o.g[0][0]]--;
    System.out.println(o.g[1][0] + " " + o.g[0][1] + " " + o.g[0][o.g[0][1]]);
    t(() -> { o.g[5][1] = val(1); });
    t(() -> { o.g[1][1] = val(1); });
    t(() -> { o.g[1][1]++; });
    t(() -> { int v = o.g[2][0]; });
    int[][][] q = new int[2][2][2];
    q[1][1][1] = 8;
    q[1][1][1] *= 2;
    System.out.println(q[1][1][1] + q[0][1][0]);
    t(() -> { q[1][1][2] = 1; });
    t(() -> { int v = q[1][2][0]; });
    int[][] jag = new int[2][];
    t(() -> { int v = jag[1][0]; });
    t(() -> { jag[1][0] = 1; });
    jag[0] = new int[] {1};
    System.out.println(jag[0][0] + " " + (jag[1] == null));
    double[] dd = {1.5};
    dd[0]++;
    dd[0] += 1;
    dd[0] *= 2;
    System.out.println(dd[0]-- + " " + dd[0]);
    float[] ff = {0.1f};
    ff[0] += 0.2f;
    ff[0]++;
    System.out.println(ff[0] + " " + ff[0]++ + " " + --ff[0]);
    String[] ss = {null, "a"};
    ss[0] += 1;
    ss[1] += 'c';
    ss[1] += 1.0;
    System.out.println(ss[0] + ss[1]);
    boolean[] bb = {true};
    bb[0] &= false;
    bb[0] |= true;
    System.out.println(bb[0]);
    char[] cc = {'a'};
    cc[0]++;
    cc[0] += 1;
    System.out.println(cc[0]);
    long[] ll = {Long.MAX_VALUE};
    ll[0]++;
    ll[0] += 2;
    System.out.println(ll[0] + " " + ll[0]--);
    Integer[] bx = {1, null};
    bx[0]++;
    bx[0] += 2;
    System.out.println(bx[0]);
    t(() -> { bx[1]++; });
    Object[] ob = {1, null};
    System.out.println(ob[1] + " " + ob[0]);
    System.out.println(TABLE[3] + " " + (TABLE[1] == 1));
    for (int k = 0, m = 9; k < m; k++, m--)
      System.out.print(k + m + " ");
    System.out.println();
    byte by = (byte) 200;
    by >>>= 1;
    System.out.println(by);
    int sh = 1;
    sh <<= 33;
    System.out.println(sh);
    short st = 1;
    st *= 40000;
    System.out.println(st);
    t(() -> System.out.println("a b".split(" ")[2]));
    System.out.println(Character.toChars(65)[0] + ""
        + "x,y".split(",")[1]);
  }
}
