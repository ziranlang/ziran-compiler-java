import java.util.*;
import java.util.concurrent.*;
public class FutureParameters {
  static CompletionStage<String> name(CompletionStage<Integer> x) {
    return x.thenApply(v -> "n" + v);
  }
  static CompletableFuture<List<String>> all(
      CompletableFuture<Integer> x, CompletionStage<String> y) {
    return x.thenCombine(y, (a, b) -> List.of("" + a, b));
  }
  public static void main(String[] a) throws Exception {
    CompletableFuture<Integer> f = CompletableFuture.completedFuture(5);
    System.out.println(all(f, name(f)).get());
    CompletableFuture<Integer> late = new CompletableFuture<>();
    late.whenComplete((v, e) -> System.out.println(v + " " + e));
    late.completeExceptionally(new IllegalStateException("no"));
    System.out.println(late.exceptionally(e -> - 1).join());
  }
}
