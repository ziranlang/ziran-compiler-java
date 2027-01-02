/* The null checks preserve eager argument evaluation but defer supplier calls. */
static const char *objects_call(Java *j) {
  if (j->l.token.kind != TOK_NAME) {
    return NULL;
  }
  Lexer look;
  const char *op = sdk_call(j, "java.util.Objects", &look);
  if (!op) {
    return NULL;
  }
  static const char *methods[] = {"isNull",
                                  "nonNull",
                                  "equals",
                                  "deepEquals",
                                  "compare",
                                  "hashCode",
                                  "hash",
                                  "checkIndex",
                                  "checkFromToIndex",
                                  "checkFromIndexSize",
                                  "toString",
                                  "requireNonNull",
                                  "requireNonNullElse",
                                  "requireNonNullElseGet",
                                  NULL};
  int i = 0;
  while (methods[i] && strcmp(op, methods[i])) {
    i++;
  }
  if (!methods[i]) {
    return NULL;
  }
  while (j->l.token.start < look.token.start) {
    next(j);
  }
  j->objects = 1;
  write_word(j, "$objectStatic");
  if ((i > 1 && i < 4) || i == 5 || i == 6 || i == 10) {
    /* The class of a number decides here. */
    expect(j, "(");
    write_word(j, format(j, "('%s'", op));
    while (!token_is(&j->l, ")")) {
      write_word(j, ",");
      size_t start = j->length;
      if (i == 10) {
        number_text(j, start, operation(j, 2));
      } else {
        expression(j, "Object");
      }
      if (!take(j, ",")) {
        break;
      }
    }
    expect(j, ")");
    write_word(j, ")");
  } else {
    argument_list(j, format(j, "'%s'", op));
  }
  return i < 4 ? "boolean" : i < 10 ? "int" : i == 10 ? "String" : "";
}
