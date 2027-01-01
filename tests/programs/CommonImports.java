import java.util.*;
import java.util.regex.*;
import java.util.stream.*;
import java.nio.file.*;
import java.nio.charset.*;
import java.time.*;
import java.text.*;
/** Collections of any type beside patterns, dates and number formats. */
public class CommonImports {
  enum Color { RED, GREEN }
  public static void main(String[] args) throws Exception {
    Map<String, Integer> counts = new TreeMap<>();
    for (String w : "a b a c".split(" ")) counts.merge(w, 1, Integer::sum);
    for (Map.Entry<String, Integer> e : counts.entrySet()) System.out.print(e.getKey() + e.getValue() + " ");
    System.out.println();
    Matcher m = Pattern.compile("(\\w)(\\d)").matcher("a1 b2 c3");
    List<String> found = new ArrayList<>();
    while (m.find()) found.add(m.group(1) + m.group(2));
    System.out.println(found);
    System.out.println(Pattern.compile("(\\w)(\\d)").matcher("a1 b2").results().map(r -> r.group(2)).collect(Collectors.toList()));
    System.out.println(Pattern.compile(",").splitAsStream("a,b,c").collect(Collectors.joining("|")));
    DecimalFormat d = new DecimalFormat("#,##0.0");
    Map<Color, String> byColor = new EnumMap<>(Color.class);
    for (Color c : Color.values()) byColor.put(c, d.format(1234.56 * (c.ordinal() + 1)));
    System.out.println(byColor);
    SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd");
    f.setTimeZone(TimeZone.getTimeZone("UTC"));
    List<Date> dates = new ArrayList<>(List.of(new Date(86400000L), new Date(0)));
    Collections.sort(dates);
    for (Date x : dates) System.out.println(f.format(x));
    Deque<Duration> q = new ArrayDeque<>();
    q.push(Duration.ofMinutes(5));
    q.push(Duration.ofSeconds(1));
    System.out.println(q.pop() + " " + q.peek().toMinutes());
    Set<String> names = new HashSet<>(Arrays.asList("x", "y"));
    System.out.println(names.contains("x") + " " + names.size());
    System.out.println(MessageFormat.format("{0} of {1}", 3, "b"));
    System.out.println(String.join("-", names));
    PriorityQueue<Integer> pq = new PriorityQueue<>(Comparator.reverseOrder());
    pq.add(3);
    pq.add(9);
    System.out.println(pq.poll());
  }
}
