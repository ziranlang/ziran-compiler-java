import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

/** Annotations at every place where Java allows one. */
@Annotated.Info(value = "class", names = {"a", "b"})
public class Annotated {
  @Retention(RetentionPolicy.RUNTIME)
  @interface Info {
    String value() default "";

    String[] names() default {};

    Level level() default @Level(1);
  }

  @interface Level {
    int value();
  }

  @Target({ElementType.TYPE_USE, ElementType.PARAMETER})
  @interface Maybe {}

  enum Color {
    @Deprecated
    RED,
    @Info("green")
    GREEN(2);

    final int code;

    Color(@Maybe int... codes) {
      code = codes.length == 0 ? 0 : codes[0];
    }
  }

  record Point(@Maybe Integer x, @Info("y") int y) {}

  interface Shape<@Maybe T extends @Maybe Object> {
    @Maybe
    T area(@Maybe final T scale);
  }

  private final @Maybe String name;
  @Maybe List<@Maybe String> words = new ArrayList<@Maybe String>();
  Map<String, @Maybe List<@Maybe Integer>> table = new HashMap<>();
  @Maybe String @Maybe [] row = {"p", "q"};

  Annotated(@Maybe String name, final @Info(value = "n(", level = @Level(2)) int number) {
    this.name = name + number;
  }

  <@Maybe K> String show(@Maybe K key, @Maybe String @Maybe ... rest) throws @Maybe IllegalStateException {
    return key + "/" + rest.length;
  }

  static boolean less(int a, int b, int c) {
    @SuppressWarnings("unused")
    boolean low = a < b;
    @Deprecated
    final boolean high = b > c;
    return low && high;
  }

  public static void main(String @Maybe [] args) throws Exception {
    @SuppressWarnings({"unchecked", "raw"})
    Annotated a = new @Maybe Annotated("x", 1);
    a.words.add("w");
    a.table.put("k", List.of(1, 2));
    System.out.println(a.name + a.words + a.table + a.row.length + a.show(1, "u", "v"));
    BiFunction<Integer, Integer, Integer> sum = (@Maybe Integer p, final @Maybe Integer q) -> p + q;
    System.out.println(sum.apply(2, 3));
    for (@Maybe final String word : a.words) {
      System.out.println((@Maybe Object) word);
    }
    for (@Maybe int i = 0; i < 2; i++) {
      System.out.print(i);
    }
    try {
      throw new IllegalStateException("end");
    } catch (@Maybe final IllegalStateException e) {
      System.out.println(e.getMessage());
    }
    Shape<Double> circle = new Shape<>() {
      @Override
      public Double area(@Maybe Double scale) {
        @SuppressWarnings("unused")
        int unused = 0;
        return scale * 3;
      }
    };
    System.out.println(circle.area(1.5) + " " + Color.GREEN.code + Color.RED.code + new Point(4, 5));
    System.out.println(less(1, 2, 1) + " " + Annotated.class.getAnnotation(Info.class).value());
  }
}
