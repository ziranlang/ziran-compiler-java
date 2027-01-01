public class StaticOverloads {
  int n = 5;
  static String look(int a, boolean b) {
    return "static " + a + b;
  }
  String look(int a) {
    return "own " + (a + n);
  }
  static String look(String a) {
    return "text " + a;
  }
  String go() {
    return look(1) + "|" + look(2, true) + "|" + look("x") + "|" + this.look(3) + "|"
        + StaticOverloads.look("y");
  }
  static class In extends StaticOverloads {
    String look(int a) {
      return "in " + a;
    }
    String both() {
      return look(1) + "|" + look(2, false) + "|" + look("z") + "|" + super.look(4);
    }
  }
  class Deep {
    String d() {
      return look(7) + look("d");
    }
  }
  public static void main(String[] a) {
    StaticOverloads m = new StaticOverloads();
    System.out.println(m.go());
    System.out.println(new In().both());
    System.out.println(new In().go());
    System.out.println(m.new Deep().d());
    System.out.println(look("main") + look(1, true));
  }
}
