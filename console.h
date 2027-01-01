/* ---- System.out and System.err ---- */

/* The text that the JDK prints for the value in the next argument. */
static void printed_text(Java *j) {
  size_t start = j->length;
  if (!number_text(j, start, operation(j, 2))) {
    wrap(j, start, j->vectors ? "$vectorPrint(" : "String(", ")");
  }
}

/* A call on one of the two streams, whose name has been read. Returns its kind. */
static const char *print_call(Java *j, int to_error) {
  expect(j, ".");
  if (take(j, "flush")) {
    expect(j, "(");
    expect(j, ")");
    write_word(j, "void 0");
    return "void";
  }
  const char *name = identifier(j);
  int line = !strcmp(name, "println");
  int pattern = !strcmp(name, "printf") || !strcmp(name, "format");
  if (line && !to_error) {
    write_word(j, "$println(");
  } else {
    j->console = 1;
    write_word(j, "$print(");
  }
  if (pattern) {
    format_call(j);
  } else {
    expect(j, "(");
    if (line && to_error) {
      if (!token_is(&j->l, ")")) {
        printed_text(j);
        write_word(j, "+");
      }
      write_word(j, "'\\n'");
    } else if (!line) {
      printed_text(j);
    } else if (!token_is(&j->l, ")")) {
      size_t start = j->length;
      const char *printed = operation(j, 2);
      if (number_text(j, start, printed)) {
      } else if (!*printed || any_kind(j, printed)) {
        wrap(j, start, "\"\"+(", ")");
      } else if (j->vectors) {
        wrap(j, start, "$vectorPrint(", ")");
      }
    }
    expect(j, ")");
  }
  write_word(j, to_error ? ",1)" : line ? ")" : ",0)");
  return pattern ? "" : "void";
}

/* System.in, System.out and System.err, and the methods that set them, are members of a
 * class in library/. A call that prints to the console needs no stream, unless some
 * file of the program sets another one. */
static void system_stream(Java *j) {
  static const char *const members[] = {"out",   "err",    "in",
                                        "setIn", "setOut", "setErr"};
  static const char *const prints[] = {"println", "print", "printf", "format", "flush"};
  Lexer look = j->l;
  if (!token_take(&look, "System") || !token_take(&look, ".") ||
      lookup(j->declared_types, "System") || lookup(j->locals, "System")) {
    return;
  }
  size_t which = 0;
  while (which < 6 && !token_is(&look, members[which])) {
    which++;
  }
  if (which == 6) {
    return;
  }
  lex_next(&look);
  if (which < 2 && token_take(&look, ".") && !sets_streams(j)) {
    for (size_t i = 0; i < sizeof prints / sizeof *prints; i++) {
      if (token_is(&look, prints[i])) {
        return;
      }
    }
  }
  const char *file = library_path(j, "java/lang/SystemStreams");
  Name *class = file ? lookup(source_file(j, file)->units, "SystemStreams") : NULL;
  if (!class) {
    error(j, "the class SystemStreams of the Java library is missing");
  }
  name_class(j, class);
}
