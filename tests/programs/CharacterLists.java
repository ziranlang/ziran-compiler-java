import java.util.*;
import java.util.stream.*;
/** Characters in collections and streams. */
public class CharacterLists {
  public static void main(String[] args) {
    List<Character> l = List.of('a', 'b');
    System.out.println(l.stream().map(String::valueOf).collect(Collectors.joining("-")));
    System.out.println(l.stream().map(c -> String.valueOf(c)).collect(Collectors.joining("-")));
    System.out.println("abc".chars().mapToObj(c -> (char) c).map(c -> c + "!").collect(Collectors.toList()));
    System.out.println("abc".chars().mapToObj(c -> (char) c).map(String::valueOf).collect(Collectors.toList()));
    System.out.println("abc".chars().mapToObj(c -> (char) c).collect(Collectors.toList()));
    System.out.println("abc".chars().mapToObj(c -> String.valueOf((char) c)).collect(Collectors.toList()));
    System.out.println(l.stream().map(Object::toString).collect(Collectors.joining("-")));
    System.out.println(l.stream().map(Character::toUpperCase).map(Character::isLetter).collect(Collectors.toList()));
    Map<Character, Integer> m = new TreeMap<>();
    for (char c : "hello".toCharArray()) m.merge(c, 1, Integer::sum);
    System.out.println(m + " " + m.keySet() + " " + m.get('l'));
    Map<Character, Long> g = "hello".chars().mapToObj(c -> (char) c).collect(Collectors.groupingBy(c -> c, Collectors.counting()));
    System.out.println(g.get((char) 108) + " " + g.size());
  }
}
