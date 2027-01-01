import java.io.*;
public class WriterOverloads {
  static abstract class A {
    public void write(int unit) throws IOException {
      System.out.println("int");
    }
    public void write(char[] d) throws IOException {
      System.out.println("chars");
    }
    public void write(String t) throws IOException {
      System.out.println("string");
    }
    public A append(CharSequence t) {
      return this;
    }
    public A append(char t) {
      return this;
    }
  }
  static class B extends A {
    public void write(int unit) throws IOException {
      System.out.println("B int");
    }
    public void write(String t) throws IOException {
      System.out.println("B string");
    }
    public A append(char t) {
      return this;
    }
  }
  public static void main(String[] a) throws IOException {
    A b = new B();
    b.write(1);
    b.write("x");
    b.write(new char[1]);
    b.append('c').append("x");
  }
}
