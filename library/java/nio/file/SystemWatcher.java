package java.nio.file;

import java.io.IOException;
import java.lang.Turn;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

/** Looks at the folders that it watches whenever the program asks for news. */
class SystemWatcher implements WatchService {
  private final ArrayList<WatchedFolder> folders = new ArrayList<WatchedFolder>();
  private boolean closed;

  WatchKey watch(Path folder, WatchEvent.Kind<?>[] kinds) throws IOException {
    if (closed) throw new ClosedWatchServiceException();
    if (kinds.length == 0) throw new IllegalArgumentException("No events to register");
    if (!Files.isDirectory(folder)) {
      if (!Files.exists(folder)) throw new NoSuchFileException(folder.toString());
      throw new NotDirectoryException(folder.toString());
    }
    for (WatchedFolder known : folders) {
      if (known.isValid() && known.watchable().equals(folder)) {
        known.kinds = kinds;
        return known;
      }
    }
    WatchedFolder added = new WatchedFolder(folder, kinds);
    folders.add(added);
    return added;
  }

  private WatchKey news() {
    if (closed) throw new ClosedWatchServiceException();
    for (WatchedFolder folder : folders) if (folder.signals()) return folder;
    return null;
  }

  public WatchKey poll() {
    return news();
  }

  public WatchKey poll(long time, TimeUnit unit) throws InterruptedException {
    WatchKey[] found = {news()};
    if (found[0] == null) Turn.waits(() -> (found[0] = news()) != null, Turn.after(unit.toMillis(time)));
    return found[0];
  }

  public WatchKey take() throws InterruptedException {
    WatchKey[] found = {news()};
    if (found[0] == null) Turn.waits(() -> (found[0] = news()) != null, 0);
    return found[0];
  }

  public void close() {
    closed = true;
    for (WatchedFolder folder : folders) folder.cancel();
  }
}
