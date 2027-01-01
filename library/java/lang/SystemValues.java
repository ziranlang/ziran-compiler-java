package java.lang;

/** The properties of the system, and the environment of the program. */
public final class SystemValues {
  /** A property that the program has set, or cleared with null. */
  private static final class Entry {
    final String name;
    String value;
    final Entry next;

    Entry(String name, Entry next) {
      this.name = name;
      this.next = next;
    }
  }

  private static Entry entries;

  private SystemValues() {}

  private static native String variable(String name);

  private static native String property(String name);

  private static Entry find(String name) {
    if (name == null) {
      throw new NullPointerException("key can't be null");
    }
    if (name.isEmpty()) {
      throw new IllegalArgumentException("key can't be empty");
    }
    Entry entry = entries;
    while (entry != null && !entry.name.equals(name)) {
      entry = entry.next;
    }
    return entry;
  }

  public static String get(String name, String other) {
    Entry entry = find(name);
    String value = entry != null ? entry.value : given(name);
    return value == null ? other : value;
  }

  private static String given(String name) {
    switch (name) {
      case "line.separator":
        return "\n";
      case "file.separator":
        return "/";
      case "path.separator":
        return ":";
      case "file.encoding":
      case "native.encoding":
      case "stdout.encoding":
      case "stderr.encoding":
        return "UTF-8";
      case "java.version":
      case "java.specification.version":
      case "java.vm.specification.version":
        return "21";
      case "java.class.version":
        return "65.0";
      case "java.vendor":
      case "java.vm.vendor":
      case "java.vm.name":
      case "java.runtime.name":
        return "Ziran";
      case "java.class.path":
        return "";
      case "java.io.tmpdir":
      case "os.name":
      case "os.arch":
      case "os.version":
        return property(name);
      case "user.dir":
        return variable("PWD");
      case "user.home":
        return variable("HOME");
      case "user.name":
        return variable("USER");
      default:
        return null;
    }
  }

  /** Answers the value from before. */
  public static String set(String name, String value) {
    Entry entry = find(name);
    String before = entry != null ? entry.value : given(name);
    if (entry == null) {
      entries = entry = new Entry(name, entries);
    }
    entry.value = value;
    return before;
  }

  public static String environment(String name) {
    if (name == null) {
      throw new NullPointerException();
    }
    return variable(name);
  }
}
