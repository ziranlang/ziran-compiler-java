package java.util.stream;

import java.util.Iterator;

/** What the streams of objects and those of numbers share. */
public interface BaseStream<T, S> extends AutoCloseable {
  Iterator<T> iterator();

  boolean isParallel();

  S sequential();

  S parallel();

  S unordered();

  S onClose(Runnable action);

  void close();
}
