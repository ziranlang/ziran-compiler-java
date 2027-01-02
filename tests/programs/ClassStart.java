import java.util.ArrayList;
import java.util.List;

/** A class starts when the program first uses it, and its fields get their values in order. */
public class ClassStart {
  static final StringBuilder log = new StringBuilder();
  static int own = note("own");

  static int note(String text) {
    log.append(text).append(' ');
    return log.length();
  }

  static void show(String title) {
    System.out.println(title + ": " + log);
    log.setLength(0);
  }

  static class Method {
    static final int START = note("Method");

    static String get() {
      return "got";
    }
  }

  static class Field {
    static final String NAME = "constant";
    static final int SIZE = NAME.length() + note("Field");
    static int plain = 4;
    static List<String> list = new ArrayList<>();
    static final int TWICE = plain * 2;
  }

  static class Made {
    static int first = note("Made");
    static int made;
    final int number;

    Made() {
      number = ++made;
    }
  }

  static class Base {
    static String base = text("Base");

    static String text(String s) {
      note(s);
      return s;
    }
  }

  static class Sub extends Base {
    static String sub = text("Sub");

    static String both() {
      return base + sub;
    }
  }

  enum Tile {
    GRASS("grass"),
    STONE("stone");

    final String file;
    final int place;

    Tile(String file) {
      this.file = file;
      place = note(file);
    }
  }

  enum Plain {
    A,
    B;
    static final Plain[] ALL = values();

    Plain next() {
      return ALL[(ordinal() + 1) % ALL.length];
    }
  }

  static class Wrong {
    static int value = Integer.parseInt(note("Wrong") > 0 ? "x" : "1");
    static int other = 3;
  }

  /** The value of `count` is set after the constructor ran. */
  static class Single {
    static final Single ONE = new Single();
    static int count = 0;
    static int later;

    Single() {
      count++;
      later++;
      note("Single");
    }
  }

  static class Unused {
    static int never = note("never");
  }

  public static void main(String[] args) {
    show("program");
    System.out.println(Method.get());
    show("method");
    System.out.println(Field.NAME);
    show("constant");
    System.out.println(Field.plain + Field.list.size() + Field.SIZE + " " + Field.TWICE);
    show("field");
    System.out.println(new Made().number + new Made().number);
    show("constructor");
    System.out.println(Sub.both());
    show("base");
    Tile tile = args.length > 5 ? null : Tile.valueOf("STONE");
    System.out.println(tile + " " + tile.file + " " + Tile.values().length + " " + Plain.B.next());
    show("enum");
    switch (Tile.GRASS) {
      case GRASS:
        System.out.println("case " + Tile.GRASS.place);
        break;
      default:
        System.out.println("other");
    }
    for (int i = 0; i < 2; i++) {
      try {
        System.out.println(Wrong.other);
      } catch (ExceptionInInitializerError e) {
        System.out.println("error " + e.getCause());
      } catch (NoClassDefFoundError e) {
        System.out.println("no class");
      }
    }
    show("wrong");
    System.out.println(Single.count + " " + Single.later);
    show("single");
    Object o = null;
    System.out.println(o instanceof Unused);
    show("end");
  }
}
