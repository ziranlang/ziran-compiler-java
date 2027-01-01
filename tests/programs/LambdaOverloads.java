import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Overloads that differ in the kind of a lambda or in variable arguments. */
public class LambdaOverloads {
  interface Call<V> {
    V call();
  }

  enum Level {
    LOW,
    HIGH;

    static Level valueOf(int number) {
      return values()[number];
    }
  }

  static class Task<V> {
    final Call<V> call;

    Task(Call<V> call) {
      this.call = call;
    }

    Task(Runnable work, V result) {
      this(() -> {
        work.run();
        return result;
      });
    }
  }

  static int count;

  static String take(Runnable work) {
    work.run();
    return "run";
  }

  static <V> String take(Call<V> work) {
    return "call " + work.call();
  }

  static void step() {
    count++;
  }

  static int next() {
    return ++count;
  }

  static String many(Object value) {
    return "one";
  }

  static String many(Object... values) {
    return "many " + values.length;
  }

  static String sum(int a) {
    return "fixed";
  }

  static String sum(int... a) {
    return "open " + a.length;
  }

  public static void main(String[] args) {
    List<Integer> list = new ArrayList<>();
    int[] cells = {1};
    System.out.println(take(() -> System.out.println("text")) + take(() -> step()) + take(() -> next()));
    System.out.println(take(() -> list.add(4)) + take(() -> Collections.sort(list)) + take(() -> list.clear()));
    System.out.println(take(() -> cells[0]++) + take(() -> cells[0] = 5) + take(() -> "s"));
    System.out.println(take(() -> {
      step();
    }) + take(() -> {
      return 4;
    }) + take(LambdaOverloads::next));
    System.out.println(new Task<String>(() -> System.out.println("first"), "then").call.call());
    System.out.println(many("a") + many("a", "b") + many(new String[] {"a", "b", "c"}) + many());
    System.out.println(sum(1) + sum(1, 2) + sum() + sum(new int[] {1, 2, 3}));
    System.out.println(Level.valueOf(1) + " " + Level.valueOf("LOW"));
  }
}
