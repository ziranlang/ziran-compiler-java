/* Recognize qualified and explicitly imported SDK calls before ordinary member
 * lookup. Keep application classes and shadowing variables on the normal path. */
static const char *sdk_member(Java *j, const char *owner, Lexer *look) {
  *look = j->l;
  if (look->token.kind != TOK_NAME || lookup(j->locals, look->token.text) ||
      lookup(j->members, look->token.text)) {
    return NULL;
  }
  Name *import = lookup(j->declared_types, look->token.text);
  if (import) {
    if (!import->type || strcmp(import->type, owner)) {
      return NULL;
    }
    lex_next(look);
  } else {
    while (*owner) {
      size_t n = strcspn(owner, ".");
      if (look->token.kind != TOK_NAME || strlen(look->token.text) != n ||
          strncmp(look->token.text, owner, n)) {
        return NULL;
      }
      lex_next(look);
      owner += n;
      if (!*owner) {
        break;
      }
      if (!token_take(look, ".")) {
        return NULL;
      }
      owner++;
    }
  }
  if (!token_take(look, ".") || look->token.kind != TOK_NAME) {
    return NULL;
  }
  const char *method = look->token.text;
  lex_next(look);
  return method;
}

static const char *sdk_call(Java *j, const char *owner, Lexer *look) {
  const char *name = sdk_member(j, owner, look);
  return name && token_is(look, "(") ? name : NULL;
}

static const char *array_call(Java *j) {
  Lexer look;
  const char *method = sdk_call(j, "java.util.Arrays", &look);
  if (!method) {
    return NULL;
  }
  if (!strcmp(method, "deepToString") || !strcmp(method, "deepEquals")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    int equal = !strcmp(method, "deepEquals");
    size_t call = j->length, first = call;
    expect(j, "(");
    const char *kind = operation(j, 2);
    if (equal) {
      expect(j, ",");
      write_word(j, ",");
      expression(j, NULL);
    } else {
      size_t n = strcspn(kind, "[");
      j->kind_text = 1;
      wrap(j, first, format(j, "$kindText('%s',", boxed(piece(j, kind, n))), ")");
    }
    expect(j, ")");
    j->objects |= equal;
    if (equal) {
      wrap(j, call, "$objectStatic('deepEquals',", ")");
    }
    return equal ? "boolean" : "String";
  }
  int prefix = !strcmp(method, "parallelPrefix");
  if (prefix || !strcmp(method, "setAll") || !strcmp(method, "parallelSetAll")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    int lambda, count = count_arguments(j, &lambda);
    expect(j, "(");
    write_word(j, prefix ? "$arrayPrefix(" : "$arraySet(");
    const char *kind = operation(j, 2);
    const char *element = piece(j, kind, strlen(kind) > 2 ? strlen(kind) - 2 : 0);
    for (int i = 2; i < count; i++) {
      expect(j, ",");
      write_word(j, ",");
      expression(j, "int");
    }
    expect(j, ",");
    write_word(j, ",");
    int which = !strcmp(element, "int")      ? 0
                : !strcmp(element, "long")   ? 1
                : !strcmp(element, "double") ? 2
                                             : 3;
    static const char *const functions[][2] = {
        {"IntUnaryOperator", "IntBinaryOperator"},
        {"IntToLongFunction", "LongBinaryOperator"},
        {"IntToDoubleFunction", "DoubleBinaryOperator"}};
    expression(j, which < 3
                      ? format(j, "java.util.function.%s", functions[which][prefix])
                      : format(j, "java.util.function.%s<%s>",
                               prefix ? "BinaryOperator" : "IntFunction", element));
    expect(j, ")");
    write_word(j, ")");
    return "void";
  }
  const char *names[] = {"equals", "compare",     "compareUnsigned", "mismatch",
                         "fill",   "sort",        "parallelSort",    "binarySearch",
                         "copyOf", "copyOfRange", "hashCode",        "toString",
                         NULL};
  int i = 0;
  while (names[i] && strcmp(method, names[i])) {
    i++;
  }
  if (!names[i]) {
    return NULL;
  }
  Lexer call = j->l;
  Token last = j->last;
  size_t before = j->length;
  while (j->l.token.start < look.token.start) {
    next(j);
  }
  int lambda, count = count_arguments(j, &lambda);
  /* A comparator comes last. */
  int ordered = ((i == 5 || i == 6) && !(count % 2)) || (i == 7 && count % 2);
  expect(j, "(");
  size_t start = j->length;
  const char *type = operation(j, 2);
  size_t n = strcspn(type, "[");
  if (strcmp(type + n, "[]")) {
    error(j, "expected a one-dimensional array");
  }
  const char *element = source_text(j->l.source->arena, type, n);
  int numbers = !strcmp(element, "double") || !strcmp(element, "float"),
      plain = numbers || !strcmp(element, "String") || numeric_rank(element) ||
              !strcmp(element, "boolean") || !strcmp(element, "char");
  const char *objects =
      (!plain || ordered || (i == 11 && numbers)) && uses_library(j)
          ? declare_qualified(j, "java.util.ObjectArrays", "ObjectArrays")
          : NULL;
  if (objects) {
    /* A class of library/ has these for arrays of objects. */
    j->length = before;
    j->l = call;
    j->last = last;
    j->l.token.text = objects;
    return NULL;
  }
  int argc = 1;
  while (take(j, ",")) {
    write_word(j, ",");
    expression(j, NULL);
    argc++;
  }
  expect(j, ")");
  if ((i <= 3 && argc != 2 && argc != 6) ||
      ((i == 4 || i == 7) && argc != 2 && argc != 4) ||
      ((i == 5 || i == 6) && argc != 1 && argc != 3) || (i == 8 && argc != 2) ||
      (i == 9 && argc != 3) || (i >= 10 && argc != 1)) {
    error(j, "unsupported Arrays overload");
  }
  if ((i == 11) && (!strcmp(element, "double") || !strcmp(element, "float"))) {
    error(j, "unsupported floating array conversion");
  }
  if (strcmp(element, "boolean") && strcmp(element, "char") &&
      strcmp(element, "byte") && strcmp(element, "short") && strcmp(element, "int") &&
      strcmp(element, "double") && strcmp(element, "float") &&
      strcmp(element, "long") && strcmp(element, "String")) {
    error(j, "unsupported Arrays element type");
  }
  wrap(j, start, format(j, "$arrays('%s','%s',[", method, element), "])");
  return i == 0             ? "boolean"
         : i >= 4 && i <= 6 ? "void"
         : i == 8 || i == 9 ? type
         : i == 11          ? "String"
                            : "int";
}
