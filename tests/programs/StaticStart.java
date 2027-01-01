import static java.lang.Math.max;

import java.util.ArrayList;
import java.util.List;

/** A static field can need a class that comes later. Each class starts when it is first used. */
public class StaticStart {
  static final StaticStart instance = new StaticStart();
  static final List<Node> nodes = build();
  static final int total = nodes.size() + instance.node.value;
  static final int plain = 7;
  final Node node;
  StaticStart() { node = new Node(3); }
  static List<Node> build() { List<Node> l = new ArrayList<Node>(); l.add(new Node(1)); l.add(Node.NONE); return l; }
  static class Node {
    static final Node NONE = new Leaf();
    static int made;
    final int value;
    Node(int value) { this.value = value; made++; }
  }
  static class Leaf extends Node { Leaf() { super(Limits.LOW); } }
  static class Limits { static final int LOW = Integer.parseInt("-9"), HIGH = -LOW; }
  static class First { static final Second s = new Second(); static String text = s.name + "!"; }
  static class Second { String name = Third.NAMES[1]; }
  static class Third { static final String[] NAMES = {"a", Limits.HIGH + "b"}; }
  interface Shape { Shape UNIT = new Square(1); int area(); class Square implements Shape { int side; Square(int s) { side = s; } public int area() { return side * side; } } }
  enum Kind { ONE(new Extra("o")), TWO(new Extra("t")); final Extra extra; Kind(Extra e) { extra = e; } static class Extra { String s; Extra(String s) { this.s = s; } } }
  static class Statics {
  static class Base { static String text; static int n; static { text = "base"; n = 3; } }
    static class Sub extends Base { static int read() { return n + text.length(); } static String late = text + "!"; }
    static class Own extends Base { static int start; static { start = n * 2; } }
    static class Counter { static int next = 1; static int take() { return next++; } }
    static final int A = Counter.take(), B = Counter.take();
    static int[] table = new int[max(A, B) + 2];
    static { for (int i = 0; i < table.length; i++) table[i] = i * i; }
    enum Dir { UP(1), DOWN(-1); static final Dir[] ALL = values(); final int dy; Dir(int d) { dy = d; } static int sum; static { for (Dir d : ALL) sum += d.dy * 2 + 1; } }
    static void print() {
      System.out.println(Sub.read() + Sub.late + Own.start + " " + A + B + table[3] + Dir.sum + Dir.ALL.length);
    }
  }
  public static void main(String[] a) {
    Statics.print();
    System.out.println(instance.node.value + " " + nodes.size() + " " + total + " " + plain + " " + Node.NONE.value);
    System.out.println(First.text + Third.NAMES[0] + Shape.UNIT.area() + Kind.TWO.extra.s + Other.list.get(0).tag);
  }
}
class Other { static List<Tag> list = new ArrayList<Tag>(); static { list.add(new Tag()); } static class Tag { String tag = Helper.tag(); } }
class Helper { static String tag() { return "tag" + StaticStart.Limits.HIGH; } }
