package java.io;

/** The functions of a stream or reader that a library keeps. */
interface LibrarySource {
  int one() throws IOException;

  int many(Object target, int start, int count) throws IOException;

  int left() throws IOException;

  void close() throws IOException;
}
