/* ---- Method references ---- */

/* A reference is the lambda that it stands for: object::name is (a) -> object.name(a),
 * Type::name is (a) -> Type.name(a) or (a) -> a.name(), and Type::new is
 * (a) -> new Type(a). It is written as that lambda in Java and read again. */

typedef struct {
  Lexer rest;
  Token last;
  size_t consumed;
} Reread;

/* Read TEXT instead of the source, with errors at the line and column of AT. */
static Reread reread(Java *j, const char *text, size_t at) {
  Reread saved = {j->l, j->last, j->consumed};
  Source *source = source_alloc(j->l.source->arena, sizeof *source);
  *source = *j->l.source;
  size_t lines = 0, column = 0, length = strlen(text);
  for (size_t i = 0; i < at; i++) {
    int end = source->text[i] == '\n';
    lines += end;
    column = end ? 0 : column + 1;
  }
  char *copy = source_alloc(source->arena, lines + column + length + 1);
  memset(copy, '\n', lines);
  memset(copy + lines, ' ', column);
  memcpy(copy + lines + column, text, length + 1);
  source->text = copy;
  source->length = j->consumed = lines + column + length;
  j->l = (Lexer){.source = source, .rules = &java_lexer_rules, .at = lines + column};
  lex_next(&j->l);
  return saved;
}

static void resume_source(Java *j, Reread saved) {
  j->l = saved.rest;
  j->last = saved.last;
  j->consumed = saved.consumed;
}

/* From the start of a name: the tokens up to the :: behind it, if that follows. */
static int reference_path(Java *j, Lexer *end) {
  Lexer look = j->l;
  do {
    if (look.token.kind != TOK_NAME) {
      return 0;
    }
    lex_next(&look);
    Lexer type = look;
    if (token_is(&look, "<") && skip_type_arguments(&type, 0)) {
      look = type;
    }
  } while (token_take(&look, "."));
  while (token_take(&look, "[")) {
    if (!token_take(&look, "]")) {
      return 0;
    }
  }
  *end = look;
  return token_take(&look, ":") && token_is(&look, ":");
}

/* Whether the name that comes next is a variable of a method or of a class. */
static int names_value(Java *j) {
  const char *name = j->l.token.text;
  if (token_is(&j->l, "this") || token_is(&j->l, "super") || lookup(j->locals, name)) {
    return 1;
  }
  for (Name *class = j->descriptor; class; class = class->lexical) {
    if (find_member(j, own_kind(j, class), name, 0)) {
      return 1;
    }
  }
  return lookup(j->static_imports, name) && !class_of(j, name);
}

/* The tokens before END that name a type; the rest are static fields. */
static Lexer type_part(Java *j, size_t end) {
  Lexer look = j->l, found = look;
  Name *class = NULL;
  const char *simple = NULL;
  while (look.token.start < end && look.token.kind == TOK_NAME) {
    const char *name = look.token.text;
    if (class) {
      const char *nested = nested_class(j, class, name, 0);
      if (!nested) {
        break;
      }
      class = class_of(j, nested);
    } else if (simple && (*name < 'A' || *name > 'Z' ||
                          !name[strcspn(name, "abcdefghijklmnopqrstuvwxyz")])) {
      break;
    } else {
      class = class_of(j, name);
    }
    if (class || simple || (*name >= 'A' && *name <= 'Z')) {
      simple = name;
    }
    lex_next(&look);
    Lexer type = look;
    if (token_is(&look, "<") && skip_type_arguments(&type, 0)) {
      look = type;
    }
    found = look;
    token_take(&look, ".");
  }
  return found;
}

/* Whether Type::MEMBER calls the method on its first argument. */
static int takes_receiver(Java *j, const char *kind, const char *member, Name *method) {
  int count = names_count(method->arguments);
  if (!count) {
    return 0;
  }
  if (class_of(j, kind)) {
    Name *methods = NULL;
    collect_members(j, kind, member, 1, &methods, 0);
    for (Name *m = methods; m; m = m->next) {
      if (m->is_static && fits(m, count)) {
        return 0;
      }
    }
    return 1;
  }
  size_t length = strlen(member);
  if (!strcmp(kind, "Object")) {
    return 1;
  }
  if (!strcmp(kind, "String")) {
    return strcmp(member, "valueOf") && strcmp(member, "format") &&
           strcmp(member, "join") && strcmp(member, "copyValueOf");
  }
  if (boxed_kind(kind)) {
    return (length > 5 && !strcmp(member + length - 5, "Value")) ||
           !strcmp(member, "compareTo") || !strcmp(member, "equals");
  }
  const char *given = method->arguments->type;
  size_t raw = strcspn(kind, "<");
  return raw == strcspn(given, "<") && !strncmp(kind, given, raw);
}

static const char *reference_arguments(Java *j, int from, int count) {
  const char *text = "";
  for (int i = from; i < count; i++) {
    text = format(j, "%s%s$p%d", text, i > from ? "," : "", i);
  }
  return text;
}

static Name *referenced_method(Java *j, const char *target) {
  Name *method = functional_method(j, target);
  if (!method) {
    error(j, "method reference requires a functional interface");
  }
  return method;
}

/* The name behind ::, with the lambda for CALL as the value. */
static void write_reference(Java *j, const char *target, const char *call, size_t at) {
  Name *method = referenced_method(j, target);
  const char *text = format(
      j, "(%s)->%s", reference_arguments(j, 0, names_count(method->arguments)), call);
  Reread saved = reread(j, text, at);
  expression(j, target);
  resume_source(j, saved);
}

/* Type::name and Type::new, and name::method for this, super and static fields. */
static int type_reference(Java *j, const char *target) {
  Lexer end;
  if (j->l.token.kind != TOK_NAME || !reference_path(j, &end)) {
    return 0;
  }
  size_t at = j->l.token.start;
  int self = (token_is(&j->l, "this") || token_is(&j->l, "super")) && after(j, ":");
  if (names_value(j) && !self) {
    return 0;
  }
  Name *method = referenced_method(j, target);
  int count = names_count(method->arguments);
  const char *path =
      source_text(j->l.source->arena, j->l.source->text + at, end.token.start - at);
  Lexer typed = self ? end : type_part(j, end.token.start);
  const char *kind = NULL;
  if (!self && (typed.token.start == end.token.start || token_is(&typed, "["))) {
    kind = type(j);
  }
  while (j->l.token.start < end.token.start) {
    next(j);
  }
  expect(j, ":");
  expect(j, ":");
  const char *member = identifier(j), *call;
  if (kind && !strcmp(member, "new")) {
    const char *dimensions = strchr(path, '[');
    Name *class = class_of(j, kind);
    if (dimensions) {
      call = format(j, "new %.*s[$p0]%s", (int)(dimensions - path), path,
                    strchr(dimensions, ']') + 1);
    } else {
      call = format(j, "new %s%s(%s)", path,
                    class && class->parameters && !strchr(path, '<') ? "<>" : "",
                    reference_arguments(j, 0, count));
    }
  } else if (kind && takes_receiver(j, kind, member, method)) {
    const char *given = method->arguments->type;
    int unknown = !*given || (!strcmp(given, "Object") && strcmp(kind, "Object"));
    call = format(j, "%s.%s(%s)", unknown ? format(j, "((%s)$p0)", path) : "$p0",
                  member, reference_arguments(j, 1, count));
  } else {
    call = format(j, "%s.%s(%s)", path, member, reference_arguments(j, 0, count));
  }
  write_reference(j, target, call, at);
  return 1;
}

/* value::name, where the value of KIND is written since START and read once. */
static void value_reference(Java *j, const char *target, const char *kind,
                            size_t start) {
  size_t at = j->l.token.start;
  const char *value =
      source_text(j->l.source->arena, j->buffer + start, j->length - start);
  j->length = start;
  expect(j, ":");
  expect(j, ":");
  const char *member = identifier(j);
  Name *method = referenced_method(j, target), *scope = j->locals;
  write_word(j, "((");
  write_word(j, declare_local(j, "$receiver", kind));
  annotation(j, *kind ? kind : "Object");
  write_word(j,
             ")=>{if($receiver==null)throw new Error('NullPointerException');return ");
  write_reference(j, target,
                  format(j, "$receiver.%s(%s)", member,
                         reference_arguments(j, 0, names_count(method->arguments))),
                  at);
  write_word(j, ";})(");
  write_word(j, value);
  write_word(j, ")");
  j->locals = scope;
}

/* The type of a parameter that the lambda or the reference which comes next names. */
static const char *lambda_parameter_kind(Java *j, int index) {
  Lexer look = j->l, end;
  size_t at = look.token.start, last = 0;
  if (token_take(&look, "(")) {
    for (int i = 0; i <= index; i++) {
      token_take(&look, "final");
      at = look.token.start;
      if (!skip_type(&look) || look.token.kind != TOK_NAME) {
        return NULL;
      }
      last = look.token.start;
      lex_next(&look);
      if (!token_take(&look, ",") && i < index) {
        return NULL;
      }
    }
  } else if (!index && reference_path(j, &end) && !names_value(j) &&
             type_part(j, end.token.start).token.start == end.token.start) {
    lex_next(&look);
    look = end;
    lex_next(&look);
    lex_next(&look);
    last = token_is(&look, "new") ? 0 : end.token.start;
  }
  if (!last) {
    return NULL;
  }
  Reread saved =
      reread(j, source_text(j->l.source->arena, j->l.source->text + at, last - at), at);
  const char *kind = type(j);
  resume_source(j, saved);
  return kind;
}
