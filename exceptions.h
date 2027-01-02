/* ---- Exceptions of the program and catch clauses ---- */

/* The JDK exception that KIND names, or nothing. */
static const char *throwable_named(Java *j, const char *kind) {
  const Name *import = lookup(j->declared_types, kind);
  const char *full = strchr(kind, '.')        ? kind
                     : import && import->type ? import->type
                                              : format(j, "java.lang.%s", kind);
  const Name *class = class_of(j, kind);
  return (!class || class == import) && (throwable_type(full) || io_error_type(full))
             ? full
             : NULL;
}

/* The simple name of the JDK exception that CLASS extends, directly or not. */
static const char *throwable_base(Java *j, Name *class, int *direct) {
  for (int depth = 0; class && class->base && !class->prefix && depth < 60; depth++) {
    const char *base = class->base;
    const Name *import = lookup(j->declared_types, base);
    const char *full = strchr(base, '.')        ? base
                       : import && import->type ? import->type
                                                : format(j, "java.lang.%s", base);
    *direct = !depth;
    if (throwable_type(full) && !(import && !import->type)) {
      return strrchr(full, '.') + 1;
    }
    class = class_of(j, seen_kind(j, class, base));
  }
  return NULL;
}

/* The name that the exception and its base have in catch clauses and in text. */
static void throwable_names(Java *j) {
  int direct = 0;
  const char *base = throwable_base(j, j->descriptor, &direct);
  if (!base) {
    return;
  }
  write_word(j, format(j, "typeName: string = '%s%s%s';", j->package ? j->package : "",
                       j->package ? "." : "", j->owner));
  if (direct) {
    write_word(j, format(j, "baseName: string = '%s';", base));
  }
}

/* Whether a helper has errors of its own for the class NAME. */
static int helper_error(Java *j, const Name *import, const char *name) {
  const char *type = import && import->type           ? import->type
                     : lookup(j->imports, "java.sql") ? format(j, "java.sql.%s", name)
                                                      : name;
  return !strcmp(name, "java") || !strcmp(name, "javax") ||
         rs_packer_exception(j, name) || rs_packer_exception(j, type) ||
         naming_exception(type) || diagnostic_arities(type) || sql_error_type(type);
}

/* A single clause for an exception of a helper needs no choice. */
static int several_catches(Java *j) {
  Lexer look = j->l;
  lex_next(&look);
  const char *name = look.token.text;
  if (token_is(&look, "final")) {
    return 1;
  }
  for (unsigned depth = 1; depth && look.token.kind != TOK_END; lex_next(&look)) {
    if (token_is(&look, "|")) {
      return 1;
    }
    depth += token_is(&look, "(");
    depth -= token_is(&look, ")");
  }
  const Name *import = lookup(j->declared_types, name);
  int known = (import && import->type) ||
              throwable_type(format(j, "java.lang.%s", name)) ||
              !strcmp(name, "java") || !strcmp(name, "javax");
  if (!token_is(&look, "{") || (!throwable_named(j, name) && class_of(j, name)) ||
      !known || !strcmp(name, "Throwable")) {
    return 1;
  }
  unsigned depth = 0;
  do {
    depth += token_is(&look, "{");
    depth -= token_is(&look, "}");
    lex_next(&look);
  } while (depth && look.token.kind != TOK_END);
  return token_is(&look, "catch") || !helper_error(j, import, name);
}

static const char *caught_test(Java *j, const char *error, const char *name) {
  Name *class = throwable_named(j, name) ? NULL : class_of(j, name);
  if (class && !class->prefix) {
    return format(j, "%s instanceof %s", error, static_name(j, class));
  }
  /* The source may have a name of its own for the class of a library. */
  const Name *library = class ? class : class_of(j, name);
  name = library && library->prefix ? library->name : name;
  const char *simple = strrchr(name, '.');
  return error_test(j, error, simple ? simple + 1 : name);
}

static void catch_clauses(Java *j) {
  const char *error = format(j, "$error%u", ++j->serial);
  write_word(j, format(j, "catch (%s: any) { %s = $caught(%s);", error, error, error));
  do {
    const char *test = "", *name;
    int types = 0;
    expect(j, "(");
    take(j, "final");
    do {
      qualify(j);
      reference(j, 1);
      name = identifier(j);
      while (take(j, ".")) {
        name = format(j, "%s.%s", name, identifier(j));
      }
      test =
          format(j, "%s%s%s", test, types++ ? " || " : "", caught_test(j, error, name));
    } while (take(j, "|"));
    const Name *class = types == 1 ? class_of(j, name) : NULL;
    const char *kind = class && !class->prefix ? name : "$caught";
    write_word(j, format(j, "if (%s) {", test));
    Name *scope = j->locals;
    const char *key = declare_local(j, identifier(j), kind);
    write_word(j, format(j, "let %s: %s = %s;", key,
                         *kind == '$' ? "any" : mapped_type(j, kind), error));
    expect(j, ")");
    block(j);
    j->locals = scope;
    write_word(j, "} else");
  } while (take(j, "catch"));
  write_word(j, format(j, "throw %s; }", error));
  if (take(j, "finally")) {
    write_word(j, "finally");
    block(j);
  }
}

/* Whether KIND is an exception: one of the JDK, the program or a library. */
static int error_kind(Java *j, const char *kind) {
  for (int depth = 0; kind && depth < 60; depth++) {
    if (!strcmp(kind, "$caught") || throwable_named(j, kind)) {
      return 1;
    }
    Name *class = class_of(j, kind);
    kind = class && class->base ? seen_kind(j, class, class->base) : NULL;
  }
  return 0;
}

/* A method of java.lang.Throwable, for an error written since START. */
static const char *caught_member(Java *j, size_t start, const char *name) {
  enum { MESSAGE, MEMBERS, FRAMES };

  static const struct {
    const char *name, *before, *after, *result;
    int arguments, needs;
  } methods[] = {{"getMessage", "$errorMessage(", ")", "String", 0, MESSAGE},
                 {"getLocalizedMessage", "$errorMessage(", ")", "String", 0, MESSAGE},
                 {"toString", "$errorText(", ")", "String", 0, MESSAGE},
                 {"getCause", "$errorCause(", ")", "Throwable", 0, MESSAGE},
                 {"printStackTrace", "$ErrorTrace.show(", ")", "void", 0, FRAMES},
                 {"printStackTrace", "$ErrorTrace.text(", ")", "void", 1, FRAMES},
                 {"initCause", "$errorInit(", ")", "Throwable", 1, MEMBERS},
                 {"addSuppressed", "$errorSuppress(", ")", "void", 1, MEMBERS},
                 {"getSuppressed", "$errorSuppressed(", ")", "Throwable[]", 0, MEMBERS},
                 {"fillInStackTrace", "$errorFill(", ")", "Throwable", 0, MEMBERS},
                 {"getStackTrace", "$ErrorTrace.of(", ")",
                  "java.lang.StackTraceElement[]", 0, FRAMES},
                 {"setStackTrace", "$ErrorTrace.set(", ")", "void", 1, FRAMES}};

  for (size_t i = 0; i < sizeof methods / sizeof *methods; i++) {
    if (strcmp(name, methods[i].name) || !token_is(&j->l, "(") ||
        !after(j, ")") != methods[i].arguments) {
      continue;
    }
    next(j);
    j->shows_frames |= methods[i].needs == FRAMES;
    if (methods[i].arguments && !strcmp(name, "printStackTrace")) {
      /* The stream or the writer prints the text, after the error is known. */
      wrap(j, start,
           "((e: any, out: any): void => out.print$$String($ErrorTrace.text(e)))(",
           ",");
      operation(j, 2);
      expect(j, ")");
      write_word(j, ")");
      return "void";
    }
    if (methods[i].arguments) {
      write_word(j, ",");
      operation(j, 2);
    }
    expect(j, ")");
    wrap(j, start, methods[i].before, methods[i].after);
    return methods[i].result;
  }
  return NULL;
}
