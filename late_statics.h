/* ---- Static fields that start after all classes ---- */

/* The value of a static field can need a class that comes later in the file:
 *   class Game { static final Player player = new Player(); static class Player {} }
 * Java starts a class when it is first used. So such a field gets its value after all
 * classes of the file, and the fields of the classes that this needs get theirs first.
 * To find them, follow the constructors and methods that the value calls. */

typedef struct LateField {
  struct LateField *next;
  Name *class;
  int number;
  Lexer start;
  size_t end;
} LateField;

/* One member of a class: a field, a method, a constructor or a block. */
typedef struct {
  Lexer start;
  size_t end;
  const char *name; /* NULL for a block. */
  int is_static, is_method, is_constructor, is_class, is_constants;
} ClassPart;

typedef struct {
  Name *class;     /* The one whose field gets its value. */
  Name *seen;      /* The classes used, and the methods of each that were followed. */
  int asks, depth; /* Only ask whether the value needs something later. */
} LateWalk;

static void skip_part(Lexer *look, const char *open, const char *close) {
  int depth = 0;
  do {
    depth += token_is(look, open) - token_is(look, close);
    lex_next(look);
  } while (depth && look->token.kind != TOK_END);
}

static int modifier_word(const Lexer *look) {
  static const char *const words[] = {"public",    "private",  "protected",    "static",
                                      "final",     "abstract", "synchronized", "native",
                                      "transient", "volatile", "default"};
  for (size_t i = 0; i < sizeof words / sizeof *words; i++) {
    if (token_is(look, words[i])) {
      return 1;
    }
  }
  return 0;
}

/* The next member of CLASS from LOOK on, 0 at the end of its body. */
static int class_part(Name *class, Lexer *look, ClassPart *part) {
  while (token_take(look, ";")) {
  }
  *part = (ClassPart){.start = *look};
  if (token_is(look, "}") || look->token.kind == TOK_END) {
    return 0;
  }
  if (class->is_enum && look->token.start == class->body->start.token.start) {
    part->is_constants = part->is_static = 1;
    while (!token_is(look, ";") && !token_is(look, "}") &&
           look->token.kind != TOK_END) {
      if (token_is(look, "(")) {
        skip_part(look, "(", ")");
      } else if (token_is(look, "{")) {
        skip_part(look, "{", "}");
      } else {
        lex_next(look);
      }
    }
    part->end = look->token.start;
    return 1;
  }
  const char *last = NULL;
  while (look->token.kind != TOK_END) {
    if (token_take(look, "@")) {
      if (!names_class(look)) {
        lex_next(look);
        if (token_is(look, "(")) {
          skip_part(look, "(", ")");
        }
      }
      continue;
    }
    part->is_static |= token_is(look, "static");
    if (names_class(look) && !last) {
      part->is_class = 1;
    }
    if (token_is(look, "{")) {
      /* A block, or the body of a class, a method or a short record constructor. */
      if (last && !part->is_method && !part->is_class) {
        part->is_method = part->is_constructor = 1;
        part->name = last;
      }
      skip_part(look, "{", "}");
      part->end = look->token.start;
      return 1;
    }
    if (!part->is_class && !part->is_method && token_is(look, "(")) {
      part->is_method = 1;
      part->name = last;
      part->is_constructor = last && !strcmp(last, class->simple);
      skip_part(look, "(", ")");
      continue;
    }
    if (!part->is_method && !part->is_class &&
        (token_is(look, "=") || token_is(look, ";"))) {
      part->name = last;
      while (!token_is(look, ";") && look->token.kind != TOK_END) {
        if (token_is(look, "{")) {
          skip_part(look, "{", "}");
        } else {
          lex_next(look);
        }
      }
    }
    if (token_take(look, ";")) {
      part->end = look->token.start;
      return 1;
    }
    if (look->token.kind == TOK_NAME && !modifier_word(look)) {
      last = look->token.text;
    }
    lex_next(look);
  }
  return 0;
}

static Name *file_class(Java *j, const char *outer, const char *name) {
  return lookup(j->units, format(j, "%s$%s", outer, name));
}

static Name *base_unit(Java *j, Name *class);

/* The class of this file that NAME means inside CLASS. */
static Name *named_unit(Java *j, Name *class, const char *name) {
  if (*name < 'A' || *name > 'Z') {
    return NULL;
  }
  int depth = 0;
  for (Name *c = class; c && depth < 32; c = base_unit(j, c), depth++) {
    const char *outer = c->name;
    for (;;) {
      Name *found = file_class(j, outer, name);
      if (found) {
        return found;
      }
      const char *end = strrchr(outer, '$');
      if (!end) {
        break;
      }
      outer = piece(j, outer, (size_t)(end - outer));
    }
  }
  return lookup(j->units, name);
}

static Name *base_unit(Java *j, Name *class) {
  if (!class->base) {
    return NULL;
  }
  const char *base = piece(j, class->base, strcspn(class->base, "<"));
  Name *unit = lookup(j->units, base);
  return unit != class ? unit : NULL;
}

static int first_visit(Java *j, LateWalk *walk, Name *class, const char *member) {
  const char *key = member ? format(j, "%s.%s", class->name, member) : class->name;
  if (lookup(walk->seen, key)) {
    return 0;
  }
  declare(j, &walk->seen, key, NULL, 0);
  walk->seen->library = member ? NULL : class;
  return 1;
}

static int follow(Java *j, LateWalk *walk, Name *class, Lexer look, size_t end);
static void start_class(Java *j, Name *class);

/* The value uses CLASS, which starts now if it has not yet. */
static int use_class(Java *j, LateWalk *walk, Name *class) {
  if (!first_visit(j, walk, class, NULL)) {
    return 0;
  }
  if (walk->asks && class != walk->class && (!class->written || class->late_names)) {
    return 1;
  }
  Name *base = base_unit(j, class);
  if (base && use_class(j, walk, base)) {
    return 1;
  }
  if (!walk->asks) {
    start_class(j, class);
  }
  if (class->lazy && class->body && class != walk->class) {
    Lexer look = class->body->start;
    for (ClassPart part; class_part(class, &look, &part);) {
      if (part.is_static && !part.is_method && !part.is_class &&
          follow(j, walk, class, part.start, part.end)) {
        return 1;
      }
    }
  }
  return 0;
}

static int follow_constructor(Java *j, LateWalk *walk, Name *class) {
  if (!class->body || !first_visit(j, walk, class, "new")) {
    return 0;
  }
  Name *base = base_unit(j, class);
  if (base && follow_constructor(j, walk, base)) {
    return 1;
  }
  Lexer look = class->body->start;
  for (ClassPart part; class_part(class, &look, &part);) {
    if (!part.is_static && !part.is_class && (!part.is_method || part.is_constructor) &&
        follow(j, walk, class, part.start, part.end)) {
      return 1;
    }
  }
  return 0;
}

static int follow_method(Java *j, LateWalk *walk, Name *class, const char *name) {
  int found = 0;
  if (!class->body || !first_visit(j, walk, class, name)) {
    return 0;
  }
  Lexer look = class->body->start;
  for (ClassPart part; class_part(class, &look, &part);) {
    if (part.is_method && !part.is_constructor && part.name &&
        !strcmp(part.name, name)) {
      found = 1;
      if (follow(j, walk, class, part.start, part.end)) {
        return 1;
      }
    }
  }
  Name *base = found ? NULL : base_unit(j, class);
  return base && follow_method(j, walk, base, name);
}

static int follow_call(Java *j, LateWalk *walk, Name *class, const char *name) {
  for (const char *outer = class->name; outer;) {
    Name *unit = lookup(j->units, outer);
    if (unit && follow_method(j, walk, unit, name)) {
      return 1;
    }
    const char *end = strrchr(outer, '$');
    outer = end ? piece(j, outer, (size_t)(end - outer)) : NULL;
  }
  return 0;
}

/* Whether NAME is a field of CLASS, or of one around it, that starts later. */
static int late_name(Java *j, Name *class, const char *name) {
  for (const char *outer = class->name; outer;) {
    Name *unit = lookup(j->units, outer);
    if (unit && lookup(unit->late_names, name)) {
      return 1;
    }
    const char *end = strrchr(outer, '$');
    outer = end ? piece(j, outer, (size_t)(end - outer)) : NULL;
  }
  return 0;
}

/* Follow the source from LOOK to END, which is part of CLASS. */
static int follow(Java *j, LateWalk *walk, Name *class, Lexer look, size_t end) {
  int created = 0, member = 0, result = 0;
  if (++walk->depth > 100) {
    walk->depth--;
    return 0;
  }
  while (!result && look.token.kind != TOK_END && look.token.start < end) {
    Token token = look.token;
    if (token.kind != TOK_NAME) {
      member = token_is(&look, ".");
      created = 0;
      lex_next(&look);
      continue;
    }
    if (token_is(&look, "new")) {
      created = 1;
      member = 0;
      lex_next(&look);
      continue;
    }
    if (token_is(&look, "this")) {
      lex_next(&look);
      if (token_take(&look, ".")) {
        member = 0;
      }
      continue;
    }
    lex_next(&look);
    Name *unit = member ? NULL : named_unit(j, class, token.text);
    while (unit && token_is(&look, ".")) {
      Lexer next = look;
      lex_next(&next);
      Name *inner = next.token.kind == TOK_NAME
                        ? file_class(j, unit->name, next.token.text)
                        : NULL;
      if (!inner) {
        break;
      }
      unit = inner;
      lex_next(&next);
      look = next;
    }
    if (unit) {
      Lexer next = look;
      if (created && token_is(&next, "<")) {
        skip_type_arguments(&next, 0);
      }
      if (created && token_is(&next, "(")) {
        result = use_class(j, walk, unit) || follow_constructor(j, walk, unit);
      } else if (!created && (token_is(&next, ".") || token_is(&next, ":"))) {
        lex_next(&next);
        result = use_class(j, walk, unit) ||
                 (walk->asks && lookup(unit->late_names, next.token.text));
        const char *name = next.token.text;
        if (!result && next.token.kind == TOK_NAME) {
          lex_next(&next);
          result = token_is(&next, "(") && follow_method(j, walk, unit, name);
        }
      }
    } else if (token_is(&look, "(") && !member && !created) {
      result = follow_call(j, walk, class, token.text);
    } else if (token_is(&look, "(") && member) {
      /* The kind of the object is not known here. */
      for (Name *seen = walk->seen; seen && !result; seen = seen->next) {
        result = seen->library && follow_method(j, walk, seen->library, token.text);
      }
    } else if (!member && walk->asks) {
      result = late_name(j, class, token.text);
    }
    member = created = 0;
  }
  walk->depth--;
  return result;
}

static int waits_for_classes(Java *j, Name *class) {
  for (Name *unit = j->units; unit; unit = unit->next) {
    if ((unit != class && !unit->written) || unit->late_names) {
      return 1;
    }
  }
  return 0;
}

/* Whether the value from the current token on needs something later in this file. */
static int starts_after_classes(Java *j, size_t end) {
  Name *class = lookup(j->units, j->owner);
  LateWalk walk = {.class = class, .asks = 1};
  return class && class->body && waits_for_classes(j, class) &&
         follow(j, &walk, class, j->l, end);
}

/* Whether a constant of this enumeration needs something later in this file. */
static int constants_start_late(Java *j) {
  Name *class = lookup(j->units, j->owner);
  ClassPart part;
  if (!class || !class->body) {
    return 0;
  }
  Lexer look = class->body->start;
  LateWalk walk = {.class = class, .asks = 1};
  return class_part(class, &look, &part) && waits_for_classes(j, class) &&
         (follow_constructor(j, &walk, class) ||
          follow(j, &walk, class, part.start, part.end));
}

/* Whether the value of the static field PART runs code: 0 for a plain value, and -1
 * for a field without a value. */
static int runs_code(const ClassPart *part) {
  Lexer look = part->start;
  int result = -1;
  while (look.token.kind != TOK_END && look.token.start < part->end) {
    if (token_take(&look, "=")) {
      token_take(&look, "-");
      int plain = look.token.kind == TOK_NUMBER || look.token.kind == TOK_STRING ||
                  token_is(&look, "null") || token_is(&look, "true") ||
                  token_is(&look, "false");
      lex_next(&look);
      result = result > 0 || !plain || !(token_is(&look, ";") || token_is(&look, ","));
    } else {
      lex_next(&look);
    }
  }
  return result;
}

static void member(Java *j, int interface);

static const char *source_place(Java *j, Lexer look) {
  return format(j, "%zu", look.token.start);
}

/* A constructor can use static fields of its class before the class has started, as in
 *   static Item first = new Item(); static int count;
 * So fields without a value come before all code. Returns their places in the source.
 */
static Name *write_plain_statics(Java *j) {
  Name class = *j->descriptor, *written = NULL;
  class.is_enum = 0;
  Lexer start = j->l, look = start;
  int code = 0;
  for (ClassPart part; class_part(&class, &look, &part);) {
    if (!part.is_static || part.is_method || part.is_class || !part.name) {
      continue;
    }
    int runs = runs_code(&part);
    if (runs < 0 && code) {
      j->l = part.start;
      member(j, 0);
      declare(j, &written, source_place(j, part.start), NULL, 0);
    }
    code |= runs > 0;
  }
  j->l = start;
  return written;
}

static int skip_plain_static(Java *j, Name *written) {
  if (!written || !lookup(written, source_place(j, j->l))) {
    return 0;
  }
  while (!token_take(&j->l, ";")) {
    lex_next(&j->l);
  }
  j->consumed = j->l.token.start;
  return 1;
}

/* The end of the value of a field. */
static size_t value_end(Java *j) {
  Lexer look = j->l;
  while (look.token.kind != TOK_END && !token_is(&look, ";") && !token_is(&look, ",") &&
         !token_is(&look, "}")) {
    if (token_is(&look, "(")) {
      skip_part(&look, "(", ")");
    } else if (token_is(&look, "{")) {
      skip_part(&look, "{", "}");
    } else if (token_is(&look, "[")) {
      skip_part(&look, "[", "]");
    } else if (!token_is(&look, "<") || !skip_type_arguments(&look, 0)) {
      lex_next(&look);
    }
  }
  return look.token.start;
}

/* Opens the method that gives the field or the constants of this class their values. */
static void late_start(Java *j, const char *name, size_t end) {
  Name *class = lookup(j->units, j->owner);
  LateField **last = &j->late_fields;
  while (*last) {
    last = &(*last)->next;
  }
  declare(j, &class->late_names, name, NULL, 0);
  *last = source_alloc(j->l.source->arena, sizeof **last);
  **last = (LateField){
      .class = class, .number = class->late_count++, .start = j->l, .end = end};
  write_word(j, format(j, "static $late%d(): void {", (*last)->number));
}

/* Gives the fields of a class their values, unless that has begun already. */
static void start_class(Java *j, Name *class) {
  LateWalk walk = {.class = class};
  if (class->started) {
    return;
  }
  class->started = 1;
  if (class->is_enum && class->late_names) {
    follow_constructor(j, &walk, class);
  }
  for (LateField *field = j->late_fields; field; field = field->next) {
    if (field->class == class) {
      follow(j, &walk, class, field->start, field->end);
      write_word(j,
                 format(j, "/*@__PART__*/%s.$late%d();", class->name, field->number));
    }
  }
}

/* Written after the last class of a file. */
static void start_late_fields(Java *j) {
  for (LateField *field = j->late_fields; field; field = field->next) {
    start_class(j, field->class);
  }
}
