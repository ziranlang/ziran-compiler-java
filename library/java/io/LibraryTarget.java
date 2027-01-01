package java.io;

/** The functions of a stream or writer that a library keeps. */
interface LibraryTarget {
  void one(int value) throws IOException;

  void many(Object data, int start, int count) throws IOException;

  void flush() throws IOException;

  void close() throws IOException;
}
