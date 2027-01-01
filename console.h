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
  if (!line && !pattern && strcmp(name, "print")) {
    error(j, format(j, "unsupported method %s of System.%s", name,
                    to_error ? "err" : "out"));
  }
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
      if (!number_text(j, start, printed) && j->vectors) {
        wrap(j, start, "$vectorPrint(", ")");
      }
    }
    expect(j, ")");
  }
  write_word(j, to_error ? ",1)" : line ? ")" : ",0)");
  return pattern ? "" : "void";
}

/* A print method of a stream that the program has as a value. */
static int stream_print(Java *j, const char *kind, const char *name) {
  const char *simple = strncmp(kind, "java.io.", 8) ? kind : kind + 8;
  int pattern = !strcmp(name, "printf") || !strcmp(name, "format");
  if ((strcmp(simple, "PrintStream") && strcmp(simple, "PrintWriter")) ||
      lookup(j->declared_types, simple) || !token_is(&j->l, "(") ||
      (!pattern && strcmp(name, "print") && strcmp(name, "println"))) {
    return 0;
  }
  write_word(j, format(j, ".%s(", pattern ? "print" : name));
  if (pattern) {
    format_call(j);
  } else {
    expect(j, "(");
    if (!token_is(&j->l, ")")) {
      size_t start = j->length;
      number_text(j, start, operation(j, 2));
    }
    expect(j, ")");
  }
  write_word(j, ")");
  return 1;
}
