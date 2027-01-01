public class ArrayBounds {
  int[] f = new int[3];
  static float[] g = {1, 2};
  static int at(int[] p, int i) {
    return p[i];
  }
  interface R {
    void run();
  }
  static void t(String n, R r) {
    try {
      r.run();
      System.out.println(n + " ok");
    } catch (RuntimeException e) {
      System.out.println(
          n + " " + (e instanceof NullPointerException ? e.getClass() : e));
    }
  }
  public static void main(String[] a) {
    ArrayBounds o = new ArrayBounds();
    int[] n = {1, 2};
    int[][] m = new int[2][2];
    String[] s = {"a"};
    Object[] q = s;
    t("local", () -> {
      int[] k = {1};
      int v = k[1];
    });
    t("param", () -> at(n, 2));
    t("neg", () -> at(n, -1));
    t("field", () -> { int v = o.f[3]; });
    t("static", () -> { float v = g[5]; });
    t("store", () -> { o.f[3] = 1; });
    t("store local", () -> {
      int[] k = {1};
      k[1] = 2;
    });
    t("step", () -> { o.f[3]++; });
    t("plus", () -> { g[2] += 1; });
    t("grid", () -> { int v = m[1][2]; });
    t("grid store", () -> { m[2][1] = 3; });
    t("grid in", () -> { m[1][-1] = 3; });
    t("object", () -> { q[0] = 1; });
    t("empty", () -> {
      int v = new int[0][0].length;
      int[] z = {};
      z[0]++;
    });
    t("null", () -> {
      int[] z = null;
      z[0] = 1;
    });
    t("null read", () -> {
      int[] z = null;
      int l = z.length;
    });
    t("char", () -> { char c = "ab".charAt(2); });
    t("neg size", () -> { int[] z = new int[-1]; });
    t("args", () -> { String v = a[0]; });
    t("call", () -> { int v = n.clone()[9]; });
    System.out.println(o.f.length + " " + g.length + " " + m[1].length);
  }
}
