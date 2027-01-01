package java.nio.file;

import java.io.SystemFiles;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class WatchedFolder implements WatchKey {
  private static class Event implements WatchEvent<Path> {
    final WatchEvent.Kind<Path> kind;
    final Path name;
    int count = 1;

    Event(WatchEvent.Kind<Path> kind, Path name) {
      this.kind = kind;
      this.name = name;
    }

    public WatchEvent.Kind<Path> kind() {
      return kind;
    }

    public int count() {
      return count;
    }

    public Path context() {
      return name;
    }
  }

  private final Path folder;
  WatchEvent.Kind<?>[] kinds;
  private Map<String, String> seen;
  private List<WatchEvent<?>> events = new ArrayList<WatchEvent<?>>();
  private boolean valid = true, signalled;

  WatchedFolder(Path folder, WatchEvent.Kind<?>[] kinds) {
    this.folder = folder;
    this.kinds = kinds;
    seen = state();
  }

  /** The names in the folder with the time and size of each file. */
  private Map<String, String> state() {
    Map<String, String> state = new HashMap<String, String>();
    String[] names = SystemFiles.fileNames(folder.toString());
    if (names == null) return null;
    for (String name : names) {
      double[] status = SystemFiles.fileStatus(folder + "/" + name, false);
      if (status != null)
        state.put(name, status[SystemFiles.CHANGED] + " " + status[SystemFiles.CHANGED + 1] + " " + status[SystemFiles.SIZE]);
    }
    return state;
  }

  private void add(WatchEvent.Kind<Path> kind, String name) {
    for (WatchEvent.Kind<?> wanted : kinds) if (wanted == kind) events.add(new Event(kind, Path.of(name)));
  }

  boolean signals() {
    if (!valid || signalled) return false;
    Map<String, String> now = state();
    if (now == null) valid = false;
    else {
      for (String name : now.keySet()) {
        if (!seen.containsKey(name)) add(StandardWatchEventKinds.ENTRY_CREATE, name);
        else if (!seen.get(name).equals(now.get(name))) add(StandardWatchEventKinds.ENTRY_MODIFY, name);
      }
      for (String name : seen.keySet()) if (!now.containsKey(name)) add(StandardWatchEventKinds.ENTRY_DELETE, name);
      seen = now;
    }
    return signalled = !valid || !events.isEmpty();
  }

  public boolean isValid() {
    return valid;
  }

  public List<WatchEvent<?>> pollEvents() {
    List<WatchEvent<?>> taken = events;
    events = new ArrayList<WatchEvent<?>>();
    return taken;
  }

  public boolean reset() {
    if (events.isEmpty()) signalled = false;
    return valid;
  }

  public void cancel() {
    valid = false;
  }

  public Watchable watchable() {
    return folder;
  }
}
