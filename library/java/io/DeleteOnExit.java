package java.io;

import java.lang.Ending;
import java.util.ArrayList;

/** The files that go when the program ends, the last one first. */
class DeleteOnExit {
  private static ArrayList<String> paths;

  static void add(String path) {
    if (Ending.isRunning()) throw new IllegalStateException("Shutdown in progress");
    if (paths == null) {
      paths = new ArrayList<String>();
      Ending.setFiles(() -> remove());
    }
    if (!paths.contains(path)) paths.add(path);
  }

  private static void remove() {
    for (int i = paths.size() - 1; i >= 0; i--) new File(paths.get(i)).delete();
  }
}
