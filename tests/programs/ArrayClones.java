import java.util.*;
/** A clone of an array has its own elements. */
public class ArrayClones {
  int[] kept = {3, 4}; static String[] names = {"a", "b"};
  public static void main(String[] args) {
    int[] a = {1, 2};
    int[] b = a.clone();
    b[0] = 9;
    int[][] g = {{1}, {2, 3}};
    int[][] h = g.clone();
    h[0] = a;
    h[1][0] = 7;
    byte[] q = new byte[2], r = q.clone();
    r[1] = (byte) 200;
    String[] n = names.clone();
    n[0] = "z";
    int[] k = new ArrayClones().kept.clone();
    k[1]++;
    float[] f = {1.5f};
    float[] e = (float[]) f.clone();
    e[0] *= 2;
    System.out.println(Arrays.toString(a) + Arrays.toString(b) + g[0][0] + g[1][0] + h[0][1] + r[1] + q[1] + names[0] + n[0] + k[1] + f[0] + e[0] + a.clone().length);
  }
}
