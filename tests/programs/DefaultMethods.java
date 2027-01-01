interface Shape {
  float area();
  default String info() {
    return "x";
  }
  default float two() {
    return area();
  }
  default boolean me() {
    return this == null;
  }
}
public class DefaultMethods {
  public static void main(String[] args) {
    Shape l = () -> 2.5f;
    System.out.println(l.info());
    System.out.println(l.me());
    System.out.println(l.two());
  }
}
