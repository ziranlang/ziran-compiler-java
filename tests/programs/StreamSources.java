import java.io.*;
import java.util.*;
import java.util.regex.*;
import java.util.stream.*;
/** Streams from texts, patterns, readers, bit sets, builders and generators. */
public class StreamSources {
  public static void main(String[] args) throws Exception {
    System.out.println(Pattern.compile(",").splitAsStream("a,b,c").map(s -> s + "!").collect(Collectors.toList()));
    System.out.println(Pattern.compile("[a-z]([0-9])").matcher("a1 b2").results().map(r -> r.group(1)).collect(Collectors.joining("+")));
    System.out.println("x\ny\n".lines().collect(Collectors.toList()) + " " + "abc".chars().sum() + " " + "abc".chars().filter(c -> c > 'a').count());
    System.out.println("abc".chars().mapToObj(c -> String.valueOf((char) c)).collect(Collectors.joining("-")));
    System.out.println("aé".codePoints().boxed().collect(Collectors.toList()));
    BitSet bits = new BitSet(); bits.set(3); bits.set(5); System.out.println(bits.stream().sum());
    System.out.println(new Random(3).ints(3).boxed().toList() + " " + new Random(3).ints(2, 0, 10).sum() + " " + new Random(4).doubles(2).sum());
    System.out.println(new BufferedReader(new StringReader("ab\ncde")).lines().map(String::length).collect(Collectors.toList()));
    Stream.Builder<String> b = Stream.builder();
    b.add("p").add("q");
    System.out.println(b.build().count());
    System.out.println(IntStream.builder().add(3).add(4).build().sum() + " " + Stream.of(1, 2).mapMultiToInt((v, out) -> { out.accept(v); out.accept(v * 10); }).sum());
    Collector<String, ?, List<String>> c = Collectors.toList(); System.out.println(c.characteristics());
    Collector<String, StringBuilder, String> d = Collector.of(StringBuilder::new, StringBuilder::append, (x, y) -> x.append(y), StringBuilder::toString);
    System.out.println(Stream.of("m", "n").collect(d) + d.characteristics());
    Optional<String> o = Optional.of("z");
    System.out.println(o.map(String::toUpperCase).orElse("") + o.isPresent() + OptionalInt.of(4) + Optional.empty().isEmpty());
  }
}
