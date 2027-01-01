package java.nio.file;

public final class StandardWatchEventKinds {
  private static class Named<T> implements WatchEvent.Kind<T> {
    private final String name;
    private final Class<T> type;

    Named(String name, Class<T> type) {
      this.name = name;
      this.type = type;
    }

    public String name() {
      return name;
    }

    public Class<T> type() {
      return type;
    }

    public String toString() {
      return name;
    }
  }

  private StandardWatchEventKinds() {}

  public static final WatchEvent.Kind<Object> OVERFLOW = new Named<Object>("OVERFLOW", Object.class);
  public static final WatchEvent.Kind<Path> ENTRY_CREATE = new Named<Path>("ENTRY_CREATE", Path.class);
  public static final WatchEvent.Kind<Path> ENTRY_DELETE = new Named<Path>("ENTRY_DELETE", Path.class);
  public static final WatchEvent.Kind<Path> ENTRY_MODIFY = new Named<Path>("ENTRY_MODIFY", Path.class);
}
