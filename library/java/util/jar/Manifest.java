package java.util.jar;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Manifest implements Cloneable {
  private final Attributes main = new Attributes();
  private final Map<String, Attributes> entries = new HashMap<>();

  public Manifest() {}

  public Manifest(InputStream in) throws IOException {
    read(in);
  }

  public Manifest(Manifest other) {
    main.putAll(other.main);
    entries.putAll(other.entries);
  }

  public Attributes getMainAttributes() {
    return main;
  }

  public Map<String, Attributes> getEntries() {
    return entries;
  }

  public Attributes getAttributes(String name) {
    return entries.get(name);
  }

  public void clear() {
    main.clear();
    entries.clear();
  }

  /** One attribute. A line holds 72 bytes, and the next one begins with a blank. */
  private static void line(ByteArrayOutputStream out, String name, String value) {
    byte[] data = (name + ": " + value).getBytes(StandardCharsets.UTF_8);
    int column = 0;
    for (byte part : data) {
      if (column == 72) {
        end(out);
        out.write(' ');
        column = 1;
      }
      out.write(part);
      column++;
    }
    end(out);
  }

  private static void end(ByteArrayOutputStream out) {
    out.write('\r');
    out.write('\n');
  }

  private static void lines(ByteArrayOutputStream out, Attributes attributes, String done) {
    for (Map.Entry<Object, Object> entry : attributes.entrySet()) {
      String name = entry.getKey().toString();
      if (!name.equalsIgnoreCase(done)) line(out, name, (String) entry.getValue());
    }
    end(out);
  }

  public void write(OutputStream target) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    String first = "Manifest-Version", version = main.getValue(first);
    if (version == null) {
      first = "Signature-Version";
      version = main.getValue(first);
    }
    if (version == null) end(out);
    else {
      line(out, first, version);
      lines(out, main, first);
    }
    for (Map.Entry<String, Attributes> entry : entries.entrySet()) {
      line(out, "Name", entry.getKey());
      lines(out, entry.getValue(), "");
    }
    target.write(out.toByteArray());
    target.flush();
  }

  public void read(InputStream in) throws IOException {
    List<String> texts = new ArrayList<>();
    ByteArrayOutputStream line = new ByteArrayOutputStream();
    byte[] data = in.readAllBytes();
    int number = 0;
    for (int at = 0; at < data.length; ) {
      int end = at;
      while (end < data.length && data[end] != '\r' && data[end] != '\n') end++;
      if (end == data.length) break; /* A line without an end does not count. */
      number++;
      if (end - at > 512) throw new IOException("line too long (line " + number + ")");
      boolean more = end > at && data[at] == ' ';
      if (more && line.size() == 0) throw new IOException((number == 1 ? "misplaced continuation line" : "invalid manifest format") + " (line " + number + ")");
      if (!more && number > 1) {
        texts.add(line.toString("UTF-8"));
        line.reset();
      }
      line.write(data, more ? at + 1 : at, end - at - (more ? 1 : 0));
      at = end + (end + 1 < data.length && data[end] == '\r' && data[end + 1] == '\n' ? 2 : 1);
    }
    if (number > 0) texts.add(line.toString("UTF-8"));
    Attributes attributes = main;
    number = 0;
    for (String text : texts) {
      number++;
      if (text.isEmpty()) {
        attributes = null;
        continue;
      }
      int colon = text.indexOf(": ");
      if (colon < 0) throw new IOException("invalid header field (line " + number + ")");
      String name = text.substring(0, colon), value = text.substring(colon + 2);
      if (attributes != null) {
        try {
          attributes.putValue(name, value);
        } catch (IllegalArgumentException error) {
          throw new IOException("invalid header field name: " + name + " (line " + number + ")");
        }
        continue;
      }
      if (!name.equalsIgnoreCase("Name")) throw new IOException("invalid manifest format (line " + number + ")");
      attributes = entries.get(value);
      if (attributes == null) {
        attributes = new Attributes();
        entries.put(value, attributes);
      }
    }
  }

  public boolean equals(Object other) {
    return other instanceof Manifest && main.equals(((Manifest) other).main) && entries.equals(((Manifest) other).entries);
  }

  public int hashCode() {
    return main.hashCode() + entries.hashCode();
  }

  public Object clone() {
    return new Manifest(this);
  }
}
