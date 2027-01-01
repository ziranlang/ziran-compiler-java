import java.io.*;
import java.util.*;

public class EnumValues {
  enum Mood {
    GOOD,
    BAD
  }

  enum Size {
    SMALL,
    LARGE
  }

  static class Shape {
    String name() {
      return "shape";
    }
  }

  static class Circle extends Shape {
    @Override
    String name() {
      return "circle";
    }
  }

  static class Square extends Shape {
    int side = 3;
  }

  static <T extends Enum<T>> T read(Class<T> type, String name) {
    return Enum.valueOf(type, name);
  }

  static String show(Enum<?> value) {
    return value.name() + value.ordinal();
  }

  public static void main(String[] args) throws IOException {
    System.out.println(read(Mood.class, "BAD") + " " + read(Size.class, "LARGE"));
    try {
      Enum.valueOf(Mood.class, "UGLY");
    } catch (IllegalArgumentException e) {
      System.out.println(e.getMessage());
    }
    Enum<?>[] all = {Mood.GOOD, Size.LARGE};
    for (Enum<?> value : all) {
      System.out.println(show(value));
    }
    Enum raw = Mood.GOOD;
    System.out.println(raw.name() + (raw == Mood.GOOD));
    Shape[] shapes = {new Circle(), new Square(), new Shape()};
    for (Shape shape : shapes) {
      System.out.print(shape.name() + " ");
    }
    System.out.println();
    StringWriter text = new StringWriter();
    text.write("written");
    BufferedReader lines = new BufferedReader(new StringReader(text.toString() + "\nsecond"));
    System.out.println(lines.readLine() + " " + lines.readLine() + " " + lines.readLine());
  }
}
