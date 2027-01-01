import java.util.*;
public class SameClasses {
  interface View {
    String n();
  }
  interface Wide extends View {}
  static class V implements Wide {
    public String n() {
      return "v";
    }
  }
  static <T extends View> T get(Class<T> type) {
    if (type.equals(Wide.class))
      return (T) (Object) new V();
    return type == View.class ? type.cast(new V()) : null;
  }
  public static void main(String[] a) {
    System.out.println(get(Wide.class).n() + get(View.class).n() + get(V.class));
    Class<?> c = String.class;
    System.out.println(c.equals(String.class) + " " + c.equals(Integer.class) + " "
        + c.hashCode() * 0 + " " + Objects.equals(c, String.class));
    Map<Class<?>, String> m = new HashMap<>();
    m.put(String.class, "s");
    m.put(View.class, "v");
    System.out.println(m.get(View.class) + m.get(c));
  }
}
