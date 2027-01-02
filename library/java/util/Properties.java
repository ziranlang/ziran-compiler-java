package java.util;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.Charset;
import java.util.concurrent.ConcurrentHashMap;

/** Names with texts. Its entries have the order of the ConcurrentHashMap that holds them. */
public class Properties extends Hashtable<Object, Object> {
  protected volatile Properties defaults;
  private final ConcurrentHashMap<Object, Object> $held;

  public Properties() {
    this(null, 8);
  }

  public Properties(int capacity) {
    this(null, capacity);
  }

  public Properties(Properties defaults) {
    this(defaults, 8);
  }

  private Properties(Properties defaults, int capacity) {
    super(1);
    $held = new ConcurrentHashMap<Object, Object>(capacity);
    this.defaults = defaults;
  }

  public Object setProperty(String name, String value) {
    return put(name, value);
  }

  public String getProperty(String name) {
    Object value = $held.get(name);
    if (value instanceof String) return (String) value;
    return defaults != null ? defaults.getProperty(name) : null;
  }

  public String getProperty(String name, String other) {
    String value = getProperty(name);
    return value == null ? other : value;
  }

  public int size() {
    return $held.size();
  }

  public boolean isEmpty() {
    return $held.isEmpty();
  }

  public Object get(Object key) {
    return $held.get(key);
  }

  public Object getOrDefault(Object key, Object other) {
    return $held.getOrDefault(key, other);
  }

  public Object put(Object key, Object value) {
    return $held.put(key, value);
  }

  public Object putIfAbsent(Object key, Object value) {
    return $held.putIfAbsent(key, value);
  }

  public Object remove(Object key) {
    return $held.remove(key);
  }

  public boolean remove(Object key, Object value) {
    return $held.remove(key, value);
  }

  public Object replace(Object key, Object value) {
    return $held.replace(key, value);
  }

  public boolean replace(Object key, Object old, Object value) {
    return $held.replace(key, old, value);
  }

  public void clear() {
    $held.clear();
  }

  public boolean contains(Object value) {
    return $held.containsValue(value);
  }

  public boolean containsValue(Object value) {
    return $held.containsValue(value);
  }

  public boolean containsKey(Object key) {
    return $held.containsKey(key);
  }

  public Enumeration<Object> keys() {
    return new CursorEnumeration<Object>($held.keySet().iterator());
  }

  public Enumeration<Object> elements() {
    return new CursorEnumeration<Object>($held.values().iterator());
  }

  Iterator<Map.Entry<Object, Object>> entries() {
    return $held.entrySet().iterator();
  }

  MapEntry<Object, Object> find(Object key) {
    Object value = $held.get(key);
    return value == null ? null : new HeldEntry($held, key, value);
  }

  public Set<Map.Entry<Object, Object>> entrySet() {
    return $held.entrySet();
  }

  public String toString() {
    return $held.toString();
  }

  public Object clone() {
    Properties copy = new Properties(defaults);
    copy.$held.putAll($held);
    return copy;
  }

  private void collect(Map<String, String> all) {
    if (defaults != null) defaults.collect(all);
    for (Map.Entry<Object, Object> entry : $held.entrySet()) {
      Object key = entry.getKey();
      Object value = entry.getValue();
      if (key instanceof String && value instanceof String) all.put((String) key, (String) value);
    }
  }

  public Set<String> stringPropertyNames() {
    HashMap<String, String> all = new HashMap<String, String>();
    collect(all);
    return Collections.unmodifiableSet(all.keySet());
  }

  public Enumeration<Object> propertyNames() {
    Hashtable<Object, Object> all = new Hashtable<Object, Object>();
    names(all);
    return all.keys();
  }

  private void names(Hashtable<Object, Object> all) {
    if (defaults != null) defaults.names(all);
    for (Map.Entry<Object, Object> entry : $held.entrySet()) {
      all.put((String) entry.getKey(), entry.getValue());
    }
  }

  private static String shown(String value) {
    return value.length() > 40 ? value.substring(0, 37) + "..." : value;
  }

  private ArrayList<String> lines() {
    HashMap<String, String> all = new HashMap<String, String>();
    collect(all);
    ArrayList<String> lines = new ArrayList<String>();
    lines.add("-- listing properties --");
    for (Map.Entry<String, String> entry : all.entrySet()) {
      lines.add(entry.getKey() + "=" + shown(entry.getValue()));
    }
    return lines;
  }

  public void list(PrintStream out) {
    for (String line : lines()) out.println(line);
  }

  public void list(PrintWriter out) {
    for (String line : lines()) out.println(line);
  }

  public void load(InputStream in) throws IOException {
    if (in == null) throw new NullPointerException("inStream parameter is null");
    load(new InputStreamReader(in, Charset.forName("ISO-8859-1")));
  }

  public void load(Reader in) throws IOException {
    if (in == null) throw new NullPointerException("reader parameter is null");
    StringBuilder line = new StringBuilder();
    boolean more = true;
    while (more) {
      line.setLength(0);
      more = read(in, line);
      int end = line.length();
      int at = 0;
      while (at < end && !separates(line.charAt(at))) {
        at += line.charAt(at) == '\\' ? 2 : 1;
      }
      int stop = Math.min(at, end);
      while (at < end && blank(line.charAt(at))) at++;
      if (at < end && (line.charAt(at) == '=' || line.charAt(at) == ':')) {
        at++;
        while (at < end && blank(line.charAt(at))) at++;
      }
      if (end > 0) put(plain(line, 0, stop), plain(line, Math.min(at, end), end));
    }
  }

  private static boolean blank(char c) {
    return c == ' ' || c == '\t' || c == '\f';
  }

  private static boolean separates(char c) {
    return c == '=' || c == ':' || blank(c);
  }

  private int ahead = -2;

  private int next(Reader in) throws IOException {
    int c = ahead;
    ahead = -2;
    return c == -2 ? in.read() : c;
  }

  /** Reads one line with its following lines into LINE, and tells whether more can come. */
  private boolean read(Reader in, StringBuilder line) throws IOException {
    boolean start = true, comment = false, escaped = false;
    while (true) {
      int c = next(in);
      if (c < 0) {
        ahead = -2;
        if (escaped) line.setLength(line.length() - 1);
        return false;
      }
      if (c == '\n' || c == '\r') {
        if (c == '\r') {
          int after = in.read();
          if (after != '\n') ahead = after;
        }
        if (escaped) {
          line.setLength(line.length() - 1);
          escaped = false;
          start = true;
          continue;
        }
        if (comment || line.length() == 0) {
          comment = false;
          start = true;
          continue;
        }
        return true;
      }
      if (comment) continue;
      if (start) {
        if (blank((char) c)) continue;
        start = false;
        if (line.length() == 0 && (c == '#' || c == '!')) {
          comment = true;
          continue;
        }
      }
      line.append((char) c);
      escaped = c == '\\' && !escaped;
    }
  }

  private static String plain(StringBuilder line, int from, int to) {
    StringBuilder out = new StringBuilder();
    for (int i = from; i < to; i++) {
      char c = line.charAt(i);
      if (c != '\\' || i + 1 >= to) {
        if (c != '\\') out.append(c);
        continue;
      }
      c = line.charAt(++i);
      if (c == 'u') {
        if (i + 4 >= to + 0 && i + 4 > to - 1) {
          throw new IllegalArgumentException("Malformed \\uxxxx encoding.");
        }
        int value = 0;
        for (int k = 0; k < 4; k++) {
          int digit = Character.digit(line.charAt(++i), 16);
          if (digit < 0) throw new IllegalArgumentException("Malformed \\uxxxx encoding.");
          value = value * 16 + digit;
        }
        out.append((char) value);
      } else {
        out.append(c == 't' ? '\t' : c == 'r' ? '\r' : c == 'n' ? '\n' : c == 'f' ? '\f' : c);
      }
    }
    return out.toString();
  }

  private static String code(char c) {
    String digits = Integer.toHexString(c).toUpperCase();
    return "\\u" + "0000".substring(digits.length()) + digits;
  }

  private static String escaped(String text, boolean name, boolean ascii) {
    StringBuilder out = new StringBuilder();
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      switch (c) {
        case ' ':
          out.append(i == 0 || name ? "\\ " : " ");
          break;
        case '\t':
          out.append("\\t");
          break;
        case '\n':
          out.append("\\n");
          break;
        case '\r':
          out.append("\\r");
          break;
        case '\f':
          out.append("\\f");
          break;
        case '\\':
        case '=':
        case ':':
        case '#':
        case '!':
          out.append('\\').append(c);
          break;
        default:
          if (ascii && (c < ' ' || c > '~')) {
            out.append(code(c));
          } else {
            out.append(c);
          }
      }
    }
    return out.toString();
  }

  private static void comment(BufferedWriter out, String text) throws IOException {
    out.write("#");
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      if (c > 255) {
        out.write(code(c));
      } else if (c == '\n' || c == '\r') {
        out.newLine();
        if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') i++;
        char after = i + 1 < text.length() ? text.charAt(i + 1) : ' ';
        if (after != '#' && after != '!') out.write("#");
      } else {
        out.write(c);
      }
    }
    out.newLine();
  }

  private void write(BufferedWriter out, String comments, boolean ascii) throws IOException {
    if (comments != null) comment(out, comments);
    out.write("#" + new Date().toString());
    out.newLine();
    for (Map.Entry<Object, Object> entry : $held.entrySet()) {
      out.write(escaped((String) entry.getKey(), true, ascii));
      out.write("=");
      out.write(escaped((String) entry.getValue(), false, ascii));
      out.newLine();
    }
    out.flush();
  }

  public void store(Writer out, String comments) throws IOException {
    write(out instanceof BufferedWriter ? (BufferedWriter) out : new BufferedWriter(out), comments, false);
  }

  public void store(OutputStream out, String comments) throws IOException {
    write(new BufferedWriter(new OutputStreamWriter(out, Charset.forName("ISO-8859-1"))), comments, true);
  }

  public void save(OutputStream out, String comments) {
    try {
      store(out, comments);
    } catch (IOException ignored) {
      // This old method has no way to tell.
    }
  }

  private static String marked(String text) {
    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
  }

  public void storeToXML(OutputStream out, String comment) throws IOException {
    storeToXML(out, comment, "UTF-8");
  }

  public void storeToXML(OutputStream out, String comment, Charset charset) throws IOException {
    storeToXML(out, comment, charset.name());
  }

  public void storeToXML(OutputStream out, String comment, String encoding) throws IOException {
    StringBuilder text = new StringBuilder("<?xml version=\"1.0\" encoding=\"" + encoding
        + "\"?>\n<!DOCTYPE properties SYSTEM \"http://java.sun.com/dtd/properties.dtd\">\n"
        + "<properties>\n");
    if (comment != null) text.append("<comment>" + marked(comment) + "</comment>\n");
    for (Map.Entry<Object, Object> entry : $held.entrySet()) {
      text.append("<entry key=\"" + marked((String) entry.getKey()) + "\">"
          + marked((String) entry.getValue()) + "</entry>\n");
    }
    out.write(text.append("</properties>\n").toString().getBytes(Charset.forName(encoding)));
    out.flush();
  }

  private static String unmarked(String text) {
    StringBuilder out = new StringBuilder();
    int at = 0;
    while (at < text.length()) {
      int and = text.indexOf('&', at);
      int end = and < 0 ? -1 : text.indexOf(';', and);
      if (end < 0) break;
      out.append(text.substring(at, and));
      String name = text.substring(and + 1, end);
      if (name.startsWith("#x")) {
        out.appendCodePoint(Integer.parseInt(name.substring(2), 16));
      } else if (name.startsWith("#")) {
        out.appendCodePoint(Integer.parseInt(name.substring(1)));
      } else {
        out.append(name.equals("lt") ? "<" : name.equals("gt") ? ">" : name.equals("amp") ? "&"
            : name.equals("quot") ? "\"" : name.equals("apos") ? "'" : "&" + name + ";");
      }
      at = end + 1;
    }
    return out.append(text.substring(at)).toString();
  }

  public void loadFromXML(InputStream in) throws IOException {
    String text = new String(in.readAllBytes(), Charset.forName("UTF-8"));
    in.close();
    if (text.indexOf("<properties") < 0) {
      throw new InvalidPropertiesFormatException("jdk.internal.org.xml.sax.SAXParseException; Premature end of file.");
    }
    int at = 0;
    while ((at = text.indexOf("<entry", at)) >= 0) {
      int close = text.indexOf('>', at);
      int key = text.indexOf("key=", at) + 4;
      if (close < 0 || key < 4) break;
      char quote = text.charAt(key);
      int end = text.indexOf(quote, key + 1);
      close = text.indexOf('>', end);
      String name = unmarked(text.substring(key + 1, end));
      if (text.charAt(close - 1) == '/') {
        put(name, "");
        at = close;
        continue;
      }
      int stop = text.indexOf("</entry>", close);
      put(name, unmarked(text.substring(close + 1, stop)));
      at = stop;
    }
  }
}
