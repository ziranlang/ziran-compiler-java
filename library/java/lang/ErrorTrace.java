package java.lang;

/** The calls that led to an error. The engine tells the function and the line of each of them,
 * and a table of each file tells the method that holds a line. */
public final class ErrorTrace {
  /** The methods of one file as rows "class method first-line last-line". */
  private static class Table {
    final String path, text;
    final Table next;

    Table(String path, String text, Table next) {
      this.path = path;
      this.text = text;
      this.next = next;
    }
  }

  private static final StackTraceElement[] NONE = new StackTraceElement[0];
  private static Table tables;

  private ErrorTrace() {}

  private static native Object errorPart(Object error, String name);

  private static native void errorKeep(Object error, String name, Object value);

  public static void add(String path, String text) {
    tables = new Table(path, text, tables);
  }

  public static StackTraceElement[] of(Throwable error) {
    StackTraceElement[] set = (StackTraceElement[]) errorPart(error, "stackFrames");
    if (set != null) return set.clone();
    String text = (String) errorPart(error, "stack");
    if (text == null) return NONE;
    StackTraceElement[] frames = read(text);
    /* The constructors of the error itself do not count. */
    Object type = errorPart(error, "typeName");
    for (int i = 0; i < frames.length && frames[i].getMethodName().equals("<init>"); i++)
      if (frames[i].getClassName().equals(type)) return rest(frames, i + 1, frames.length - i - 1);
    return frames;
  }

  public static void set(Throwable error, StackTraceElement[] frames) {
    StackTraceElement[] kept = frames.clone();
    for (int i = 0; i < kept.length; i++) if (kept[i] == null) throw new NullPointerException("stackTrace[" + i + "]");
    errorKeep(error, "stackFrames", kept);
  }

  /** The rows "at function (file:line)" of the engine. */
  static StackTraceElement[] read(String text) {
    String[] rows = text.split("\n");
    StackTraceElement[] found = new StackTraceElement[rows.length];
    int count = 0;
    boolean inside = false; /* The last row was a block of the method in this one. */
    for (String row : rows) {
      String at = row.trim();
      int open = at.lastIndexOf(" ("), colon = at.lastIndexOf(':');
      if (!at.startsWith("at ") || open < 0) continue;
      String name = at.substring(3, open);
      boolean block = name.startsWith("<") && name.endsWith(">") && !name.equals("<lambda>");
      name = name.substring(name.lastIndexOf('>') + 1);
      name = name.substring(name.lastIndexOf('.') + 1);
      if (name.startsWith("$") || name.equals("main") && at.startsWith("at main")) continue;
      String file = colon < open ? at.substring(open + 2, at.length() - 1) : at.substring(open + 2, colon);
      int line = colon < open ? -1 : Integer.parseInt(at.substring(colon + 1, at.length() - 1));
      StackTraceElement frame = place(file, line, name.contains("$$") ? name.substring(0, name.indexOf("$$")) : name);
      if (frame == null) continue;
      if (!inside) found[count++] = frame;
      inside = block;
    }
    return rest(found, 0, count);
  }

  private static StackTraceElement[] rest(StackTraceElement[] frames, int start, int count) {
    StackTraceElement[] kept = new StackTraceElement[count];
    System.arraycopy(frames, start, kept, 0, count);
    return kept;
  }

  private static StackTraceElement place(String file, int line, String name) {
    int slash = file.lastIndexOf('/');
    boolean known = false;
    for (Table table = tables; table != null; table = table.next) {
      if (!file.equals(table.path) && !table.path.endsWith("/" + file) && !file.endsWith("/" + table.path)) continue;
      known = true;
      String best = null, source = "";
      for (String row : table.text.split(";")) {
        String[] parts = row.split(" ");
        if (parts.length < 4) {
          source = row;
          continue;
        }
        if (Integer.parseInt(parts[2]) > line || Integer.parseInt(parts[3]) < line) continue;
        /* A lambda comes before the method that holds it. */
        if (best == null || parts[1].equals(name) && !best.split(" ")[1].equals(name)) best = row + " " + source;
      }
      if (best == null) continue;
      String[] parts = best.split(" ");
      return new StackTraceElement(parts[0], parts[1], parts[4], line);
    }
    if (known) return null;
    int library = file.indexOf("library/java/"), end = file.lastIndexOf('.');
    String type = file.substring(library < 0 ? slash + 1 : library + 8, end < slash ? file.length() : end).replace('/', '.');
    return new StackTraceElement(null, library < 0 ? null : "java.base", null, type, name.isEmpty() ? "lambda" : name, file.substring(slash + 1), line);
  }

  public static void show(Throwable error) {
    ErrorOutput.write(text(error));
  }

  /** What printStackTrace prints. */
  public static String text(Throwable error) {
    StringBuilder text = new StringBuilder();
    write(text, error, NONE, "", "", new Throwable[0]);
    return text.toString();
  }

  private static void write(StringBuilder text, Throwable error, StackTraceElement[] around, String indent, String title, Throwable[] above) {
    text.append(indent).append(title);
    for (Throwable seen : above) {
      if (seen == error) {
        text.append("[CIRCULAR REFERENCE: ").append(error.toString()).append("]\n");
        return;
      }
    }
    text.append(error.toString()).append('\n');
    StackTraceElement[] frames = of(error);
    int last = frames.length, other = around.length;
    while (last > 0 && other > 0 && frames[last - 1].equals(around[other - 1])) {
      last--;
      other--;
    }
    for (int i = 0; i < last; i++) text.append(indent).append("\tat ").append(frames[i].toString()).append('\n');
    if (last < frames.length) text.append(indent).append("\t... ").append(frames.length - last).append(" more\n");
    Throwable[] seen = new Throwable[above.length + 1];
    System.arraycopy(above, 0, seen, 0, above.length);
    seen[above.length] = error;
    for (Throwable also : error.getSuppressed()) write(text, also, frames, indent + "\t", "Suppressed: ", seen);
    Throwable cause = error.getCause();
    if (cause != null) write(text, cause, frames, indent, "Caused by: ", seen);
  }
}
