/* ---- Streams of java.io in the helpers of other packages ----
 * The streams themselves are Java classes in library/. */

/* The interfaces that texts and builders have in common. */
static int loose_type(const char *name) {
  static const char *const names[] = {"Appendable", "java.lang.Appendable", "Readable",
                                      "java.lang.Readable"};
  for (size_t i = 0; i < sizeof names / sizeof *names; i++) {
    if (!strcmp(name, names[i])) {
      return 1;
    }
  }
  return 0;
}

/* The names of the classes of java.io that helpers make. */
static void emit_streams(Java *j) {
  if (j->serial_rows) {
    language_import(j, "java/io/ByteArrayInputStream", "$BytesInput");
    language_import(j, "java/io/CharArrayReader", "$CharsInput");
  }
  if (j->image_stream) {
    language_import(j, "java/io/ModifiedUtf", "$ModifiedUtf");
  }
}
