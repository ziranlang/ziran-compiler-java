import java.util.*;
public class LongStreamsSum {
  static long f(int n) {
    return n < 2 ? n : f(n - 1) + f(n - 2);
  }
  public static void main(String[] a) {
    long[] dp = new long[93];
    dp[1] = 1;
    for (int i = 2; i < 93; i++)
      dp[i] = dp[i - 1] + dp[i - 2];
    System.out.println(dp[92]);
    System.out.println(f(20));
  }
}
