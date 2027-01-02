/* ---- Classes written with their package ----
 * A program can write java.util.List without an import, often because its List is
 * another class. Each such name becomes the name that the class has in this source, in
 * a copy of the text that keeps every position. */

/* Whether the source declares a class SIMPLE itself. */
static int declares_class(Java *j, const char *simple) {
  for (Lexer look = j->l; look.token.kind != TOK_END;) {
    int declares = names_class(&look);
    lex_next(&look);
    if (declares && token_is(&look, simple)) {
      return 1;
    }
  }
  return 0;
}

/* Whether NAME starts a name like `pack.Type`: the source uses it only before a dot, so
 * that it is no variable. */
static int names_package(Java *j, const char *name) {
  int member = 0;
  for (Lexer look = j->l; look.token.kind != TOK_END;) {
    int starts = !member && token_is(&look, name);
    member = token_is(&look, ".");
    lex_next(&look);
    if (starts && !token_is(&look, ".")) {
      return 0;
    }
  }
  return 1;
}

static Name *written_class(Java *j, const char *qualified, const char *simple,
                           size_t at) {
  const char *file = source_import(j, qualified, at);
  return file ? lookup(source_file(j, file)->units, simple)
              : library_class(j, qualified);
}

/* Whether the source writes SIMPLE without a package, so that it means another class.
 */
static int names_alone(Java *j, const char *simple) {
  int member = 0;
  for (Lexer look = j->l; look.token.kind != TOK_END; lex_next(&look)) {
    if (!member && token_is(&look, simple)) {
      return 1;
    }
    member = token_is(&look, ".");
  }
  return 0;
}

/* Whether the class QUALIFIED of the JDK can get a name as if an import named it. The
 * desktop packages have their own way for a full name. */
static int names_like_import(Java *j, const char *qualified, const char *simple) {
  static const char *const own[] = {"applet.", "awt.", "beans.", "rmi.", "sql."};
  if (java_profile() != JAVA_JDK || strncmp(qualified, "java.", 5)) {
    return 0;
  }
  for (size_t i = 0; i < sizeof own / sizeof *own; i++) {
    if (!strncmp(qualified + 5, own[i], strlen(own[i]))) {
      return 0;
    }
  }
  int top =
      !strncmp(qualified, "java.util.", 10) || !strncmp(qualified, "java.math.", 10);
  return (top && qualified + 10 == strstr(qualified, simple)) ||
         library_file(j, qualified) || sdk_class(j, qualified);
}

/* The name for a class of the JDK, as if an import named it. */
static const char *written_binding(Java *j, const char *qualified, const char *simple,
                                   size_t at) {
  if (!names_like_import(j, qualified, simple)) {
    return NULL;
  }
  if (!strncmp(qualified, "java.lang.", 10) && !strchr(qualified + 10, '.')) {
    /* These need no import. */
    return lookup(j->declared_types, simple) || declares_class(j, simple) ||
                   (j->package &&
                    source_import(j, format(j, "%s.%s", j->package, simple), at))
               ? NULL
               : simple;
  }
  qualified = shipped_class(j, qualified);
  Name *declared = lookup(j->declared_types, simple);
  if (declared && declared->type && !strcmp(declared->type, qualified)) {
    return simple;
  }
  const char *name = simple;
  if (declared || names_alone(j, simple)) {
    if (*qualified == '$') {
      return NULL; /* written_class() has a name for a class with a source. */
    }
    name = format(j, "$$%s", simple);
  }
  Name *members = NULL;
  binding(j, qualified, name == simple ? simple : format(j, "%s as %s", simple, name),
          at, &members);
  declare(j, &j->declared_types, name, qualified, 0);
  j->declared_types->members = members;
  return name;
}

/* The name of an interface of the JDK in the head of a class, which needs no source. */
static const char *written_interface(Java *j, const char *qualified, const char *simple,
                                     size_t at) {
  if (declares_class(j, simple)) {
    return NULL;
  }
  Name *declared = lookup(j->declared_types, simple);
  if (declared) {
    return declared->type && !strcmp(declared->type, qualified) ? simple : NULL;
  }
  if (!strncmp(qualified, "java.lang.", 10) &&
      qualified + 10 == strstr(qualified, simple)) {
    return simple;
  }
  if (!function_type(qualified)) {
    return NULL;
  }
  Name *members = NULL;
  binding(j, qualified, simple, at, &members);
  declare(j, &j->declared_types, simple, qualified, 0);
  j->declared_types->members = members;
  return simple;
}

static void written_names(Java *j) {
  char *text = NULL;
  Name *known = NULL;
  int member = 0, head = 0;
  for (Lexer look = j->l; look.token.kind != TOK_END;) {
    Token first = look.token;
    lex_next(&look);
    if (first.kind == TOK_NAME &&
        (!strcmp(first.text, "extends") || !strcmp(first.text, "implements"))) {
      head = 1;
    } else if (first.kind == TOK_OPERATOR && strchr("{;(", *first.text)) {
      head = 0;
    }
    if (member || first.kind != TOK_NAME || *first.text < 'a' || *first.text > 'z' ||
        !token_is(&look, ".")) {
      member = first.kind == TOK_OPERATOR && !strcmp(first.text, ".");
      continue;
    }
    const char *qualified = first.text, *simple = NULL;
    size_t end = 0;
    while (!simple && token_take(&look, ".") && look.token.kind == TOK_NAME &&
           strlen(qualified) < 400) {
      const char *part = look.token.text;
      qualified = format(j, "%s.%s", qualified, part);
      simple = *part >= 'A' && *part <= 'Z' ? part : NULL;
      end = look.token.end;
      lex_next(&look);
    }
    if (!simple || (strchr(qualified, '.') + 1 == strstr(qualified, simple) &&
                    (!source_import(j, qualified, first.start) ||
                     !names_package(j, first.text)))) {
      continue;
    }
    Name *seen = lookup(known, qualified);
    if (!seen) {
      declare(j, &known, qualified, NULL, 0);
      seen = known;
      seen->type = written_binding(j, qualified, simple, first.start);
      Name *class =
          seen->type ? NULL : written_class(j, qualified, simple, first.start);
      if (class && declares_class(j, simple)) {
        declare(j, &j->declared_types, format(j, "$$%s", simple), class->name, 0);
        import_library(j, class, j->declared_types->name);
      }
      if (class) {
        seen->type = unaliased(j, library_name(j, class));
        if (strlen(seen->type) > strlen(qualified)) {
          seen->type = format(j, "$$%u", ++j->serial);
          declare_last(j, &j->declared_types, seen->type, class->name)->library = class;
          spelling(j, class, NULL)->type = seen->type;
        }
      }
    }
    if (!seen->type && head) {
      seen->type = written_interface(j, qualified, simple, first.start);
    }
    size_t length = seen->type ? strlen(seen->type) : 0;
    if (!length || length > end - first.start) {
      continue;
    }
    if (!text) {
      text = source_text(j->l.source->arena, j->l.source->text, j->l.source->length);
    }
    memcpy(text + first.start, seen->type, length);
    for (size_t i = first.start + length; i < end; i++) {
      text[i] = text[i] == '\n' ? '\n' : ' ';
    }
  }
  if (text) {
    Source *source = source_alloc(j->l.source->arena, sizeof *source);
    *source = *j->l.source;
    source->text = text;
    size_t at = j->l.token.start;
    j->l = (Lexer){.source = source, .rules = &java_lexer_rules, .at = at};
    lex_next(&j->l);
  }
}
