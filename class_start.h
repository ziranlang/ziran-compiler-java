/* ---- Which classes start when they are first used ----
 *
 * Java starts a class at its first use. The values of most static fields do not show
 * when they were computed, so their classes start with the program and reading such a
 * field costs nothing more. A class starts late when it has a static block, or a static
 * field whose value does something that shows: it calls code of the program that does,
 * loads something, or reads what exists only once the program runs, as in
 *   static Texture sheet = new Texture(Gdx.files.internal("sheet.png")); */

enum { ACTS_UNKNOWN, ACTS_ASKED, ACTS_NO, ACTS_YES };

typedef struct ActsWalk {
  Name *class; /* The one that would start. */
  Name *seen;  /* The methods and constructors that were followed. */
  int depth;
} ActsWalk;

static int acts(Java *j, ActsWalk *walk, Name *class, Lexer look, size_t end);

static int starts_with(const char *text, const char *prefix) {
  return !strncmp(text, prefix, strlen(prefix));
}

/* Whether creating an object of the library class NAME, or calling its method METHOD,
 * does nothing that shows. */
static int quiet_library(const char *name, const char *method) {
  static const char *const quiet[] = {"java.util.", "java.math.", "java.text.",
                                      "com.badlogic.gdx.math.",
                                      "com.badlogic.gdx.utils."};
  static const char *const loud[] = {"com.badlogic.gdx.utils.TimeUtils",
                                     "com.badlogic.gdx.utils.Timer"};
  static const char *const values[] = {
      "Object", "String",   "StringBuilder", "StringBuffer", "Integer",
      "Long",   "Short",    "Byte",          "Character",    "Boolean",
      "Float",  "Double",   "Number",        "Math",         "StrictMath",
      "Enum",   "Iterable", "Comparable",    "Runnable"};
  for (size_t i = 0; i < sizeof loud / sizeof *loud; i++) {
    if (!strcmp(name, loud[i])) {
      return 0;
    }
  }
  if (!strcmp(name, "com.badlogic.gdx.math.MathUtils") &&
      starts_with(method, "random")) {
    return 0;
  }
  for (size_t i = 0; i < sizeof quiet / sizeof *quiet; i++) {
    if (starts_with(name, quiet[i])) {
      return 1;
    }
  }
  const char *plain = starts_with(name, "java.lang.") ? name + 10 : name;
  for (size_t i = 0; i < sizeof values / sizeof *values; i++) {
    if (!strcmp(plain, values[i])) {
      return 1;
    }
  }
  return !strcmp(name, "com.badlogic.gdx.graphics.Color");
}

/* The full name of the class that the source calls NAME, if it is not of the program.
 */
static const char *library_class_name(Java *j, const char *name) {
  Name *declared = lookup(j->declared_types, name);
  return declared && declared->type ? declared->type : name;
}

static int acts_once(Java *j, ActsWalk *walk, Name *class, const char *member) {
  const char *key = format(j, "%s.%s", class->name, member);
  if (lookup(walk->seen, key)) {
    return 0;
  }
  declare(j, &walk->seen, key, NULL, 0);
  return 1;
}

/* Whether a new object of CLASS does something that shows. */
static int constructor_acts(Java *j, ActsWalk *walk, Name *class) {
  if (!class->body) {
    return 1;
  }
  if (!acts_once(j, walk, class, "new")) {
    return 0;
  }
  if (class->base) {
    const char *name = piece(j, class->base, strcspn(class->base, "<"));
    Name *base = base_unit(j, class);
    if (base ? constructor_acts(j, walk, base)
             : !quiet_library(library_class_name(j, name), "new")) {
      return 1;
    }
  }
  Lexer look = class->body->start;
  for (ClassPart part; class_part(class, &look, &part);) {
    if (!part.is_static && !part.is_class && (!part.is_method || part.is_constructor) &&
        acts(j, walk, class, part.start, part.end)) {
      return 1;
    }
  }
  return 0;
}

/* Whether a method NAME of CLASS, or of a class around it, does something that shows.
 * A method that is not found is one of a library. */
static int method_acts(Java *j, ActsWalk *walk, Name *class, const char *name,
                       int *found) {
  for (int depth = 0; class && depth < 32; class = base_unit(j, class), depth++) {
    if (!class->body) {
      return 0;
    }
    Lexer look = class->body->start;
    for (ClassPart part; class_part(class, &look, &part);) {
      if (part.is_method && !part.is_constructor && part.name &&
          !strcmp(part.name, name)) {
        *found = 1;
        if (acts_once(j, walk, class, format(j, "%s@%zu", name, part.end)) &&
            acts(j, walk, class, part.start, part.end)) {
          return 1;
        }
      }
    }
    if (*found) {
      return 0;
    }
  }
  return 0;
}

static int own_method_acts(Java *j, ActsWalk *walk, Name *class, const char *name) {
  int found = 0;
  for (const char *outer = class->name; outer;) {
    Name *unit = lookup(j->units, outer);
    if (unit && method_acts(j, walk, unit, name, &found)) {
      return 1;
    }
    const char *end = found ? NULL : strrchr(outer, '$');
    outer = end ? piece(j, outer, (size_t)(end - outer)) : NULL;
  }
  return !found && strcmp(name, "values") && strcmp(name, "valueOf") &&
         strcmp(name, "super") && strcmp(name, "this");
}

enum { NO_STATIC, FIXED_VALUE, FIXED_OBJECT, CHANGEABLE };

/* What the static field NAME of CLASS is. */
static int static_field(Name *class, const char *name) {
  Lexer look = class->body->start;
  for (ClassPart part; class_part(class, &look, &part);) {
    if (!part.is_static || part.is_method || part.is_class || !part.name ||
        strcmp(part.name, name)) {
      continue;
    }
    Lexer first = part.start;
    int fixed = class->is_interface;
    while (first.token.start < part.end &&
           (modifier_word(&first) || token_is(&first, "@"))) {
      fixed |= token_is(&first, "final");
      if (token_take(&first, "@")) {
        lex_next(&first);
        if (token_is(&first, "(")) {
          skip_part(&first, "(", ")");
        }
      } else {
        lex_next(&first);
      }
    }
    Lexer type = first;
    lex_next(&first);
    return !fixed ? CHANGEABLE
           : type.token.kind == TOK_NAME && !token_is(&first, "[") &&
                   (primitive_kind(type.token.text) || token_is(&type, "String"))
               ? FIXED_VALUE
               : FIXED_OBJECT;
  }
  return NO_STATIC;
}

/* Whether the code after the name of a static field of CLASS, at LOOK, does something
 * that shows, or reads what the program can have changed. */
static int field_acts(const ActsWalk *walk, const Name *class, int field,
                      const Lexer *look) {
  return class != walk->class &&
         (field == CHANGEABLE || (field == FIXED_OBJECT && token_is(look, ".")));
}

/* The same for NAME without a class before it. */
static int own_field_acts(Java *j, ActsWalk *walk, Name *class, const char *name,
                          const Lexer *look) {
  for (const char *outer = class->name; outer;) {
    Name *unit = lookup(j->units, outer);
    for (int depth = 0; unit && unit->body && depth < 32; depth++) {
      int field = static_field(unit, name);
      if (field) {
        return field_acts(walk, unit, field, look);
      }
      unit = base_unit(j, unit);
    }
    const char *end = strrchr(outer, '$');
    outer = end ? piece(j, outer, (size_t)(end - outer)) : NULL;
  }
  return 0;
}

/* Whether the value of a static final field, from LOOK to END, is a constant of Java,
 * which can be read before its class has started. */
static int constant_value(Java *j, Lexer look, size_t end) {
  while (look.token.kind != TOK_END && look.token.start < end) {
    Token token = look.token;
    lex_next(&look);
    if (token.kind != TOK_NAME || !strcmp(token.text, "true") ||
        !strcmp(token.text, "false") || primitive_kind(token.text) ||
        !strcmp(token.text, "String")) {
      continue;
    }
    const Name *field = named_member(j->members, token.text, 0);
    if (token_is(&look, ".")) {
      Name *class = class_of(j, token.text);
      lex_next(&look);
      field = class && !class->prefix ? named_member(class->members, look.token.text, 0)
                                      : NULL;
      lex_next(&look);
    }
    if (!field || !field->is_field || !field->is_constant || token_is(&look, "(")) {
      return 0;
    }
  }
  return 1;
}

static int starts_at_use(Java *j, Name *class);

/* Whether the code from LOOK to END, a part of CLASS, does something that shows. */
static int acts(Java *j, ActsWalk *walk, Name *class, Lexer look, size_t end) {
  if (walk->depth > 60) {
    return 1;
  }
  walk->depth++;
  int created = 0, member = 0, result = 0;
  while (!result && look.token.kind != TOK_END && look.token.start < end) {
    Token token = look.token;
    if (token_take(&look, "->")) {
      /* The body of a lambda runs later. */
      int depth = 0;
      while (look.token.kind != TOK_END && look.token.start < end) {
        if (!depth && (token_is(&look, ",") || token_is(&look, ";") ||
                       token_is(&look, ")") || token_is(&look, "}"))) {
          break;
        }
        depth += token_is(&look, "(") + token_is(&look, "{") + token_is(&look, "[") -
                 token_is(&look, ")") - token_is(&look, "}") - token_is(&look, "]");
        int closed = token_is(&look, "}") && !depth;
        lex_next(&look);
        if (closed) {
          break;
        }
      }
      member = created = 0;
      continue;
    }
    if (token.kind != TOK_NAME) {
      member = token_is(&look, ".") || token_is(&look, "::") || token_is(&look, "@");
      lex_next(&look);
      created = 0;
      continue;
    }
    if (token_is(&look, "new")) {
      created = 1;
      member = 0;
      lex_next(&look);
      continue;
    }
    if (token_is(&look, "throw") || token_is(&look, "synchronized") ||
        (!member && !created && token_is(&look, "Gdx"))) {
      result = 1;
      break;
    }
    lex_next(&look);
    if (token.text && !strcmp(token.text, "this")) {
      member = 0;
      if (token_is(&look, ".")) {
        lex_next(&look);
      }
      continue;
    }
    Name *unit = member ? NULL : named_unit(j, class, token.text);
    const char *library = NULL;
    if (!unit && !member && *token.text >= 'A' && *token.text <= 'Z') {
      library = library_class_name(j, token.text);
    }
    while ((unit || library) && token_is(&look, ".")) {
      Lexer next = look;
      lex_next(&next);
      const char *text = next.token.kind == TOK_NAME ? next.token.text : "";
      Name *inner = unit ? file_class(j, unit->name, text) : NULL;
      if (!inner && !(library && *text >= 'A' && *text <= 'Z' && created)) {
        break;
      }
      unit = inner;
      lex_next(&next);
      look = next;
    }
    if (created) {
      Lexer next = look;
      if (token_is(&next, "<")) {
        skip_type_arguments(&next, 0);
      }
      if (token_is(&next, "(")) {
        result = unit ? starts_at_use(j, unit) || constructor_acts(j, walk, unit)
                      : !library || !quiet_library(library, "new");
        /* The methods of a class without a name run later. */
        Lexer body = next;
        skip_part(&body, "(", ")");
        if (!result && token_is(&body, "{")) {
          result = acts(j, walk, class, next, body.token.start);
          skip_part(&body, "{", "}");
          look = body;
        }
      }
    } else if ((unit || library) && token_is(&look, ".")) {
      Lexer next = look;
      lex_next(&next);
      const char *name = next.token.kind == TOK_NAME ? next.token.text : NULL;
      if (name && strcmp(name, "class")) {
        lex_next(&next);
        int called = token_is(&next, "("), found = 0;
        if (unit) {
          result =
              starts_at_use(j, unit) ||
              (called
                   ? method_acts(j, walk, unit, name, &found) ||
                         (!found && strcmp(name, "values") && strcmp(name, "valueOf"))
                   : unit->body &&
                         field_acts(walk, unit, static_field(unit, name), &next));
        } else {
          Name *other = class_of(j, library);
          const Name *field =
              other && other->home ? named_member(other->members, name, 0) : NULL;
          result = other && other->home && !other->prefix
                       ? other->lazy || called || (field && !field->is_final)
                       : called && !quiet_library(library, name);
        }
        look = next;
      }
    } else if (!member && token_is(&look, "(")) {
      result = own_method_acts(j, walk, class, token.text);
    } else if (member && token_is(&look, "(")) {
      /* The object's class is not known here: ask each class of this file. */
      int found = 0;
      for (Name *other = j->units; other && !result; other = other->next) {
        result = other->body && method_acts(j, walk, other, token.text, &found);
        found = 0;
      }
    } else if (!member) {
      result = own_field_acts(j, walk, class, token.text, &look);
    }
    member = created = 0;
  }
  walk->depth--;
  return result;
}

/* Whether the constants of the enumeration CLASS do something that shows. */
static int constants_act(Java *j, Name *class) {
  Lexer look = class->body->start;
  ClassPart part;
  ActsWalk walk = {.class = class};
  return class->is_enum && class_part(class, &look, &part) &&
         (constructor_acts(j, &walk, class) ||
          acts(j, &walk, class, part.start, part.end));
}

/* Whether CLASS, a class of this file, starts when the program first uses it. */
static int starts_at_use(Java *j, Name *class) {
  if (class->acts || !class->body || class->is_interface || class->is_annotation) {
    return class->acts == ACTS_YES;
  }
  class->acts = ACTS_ASKED;
  int result = constants_act(j, class);
  Lexer look = class->body->start;
  for (ClassPart part; !result && class_part(class, &look, &part);) {
    ActsWalk walk = {.class = class};
    result = part.is_static && !part.is_method && !part.is_class &&
             !part.is_constants &&
             (!part.name || acts(j, &walk, class, part.start, part.end));
  }
  class->acts = result ? ACTS_YES : ACTS_NO;
  return result;
}

/* Whether the class that is being written starts when the program first uses it. The
 * classes of the library start with the program, unless they have a static block. */
static int class_waits(Java *j) {
  Name *unit = lookup(j->units, j->owner);
  return unit && !library_source(j, j->original->path) && starts_at_use(j, unit);
}

/* Whether the constants of the enumeration that is being written wait for that. */
static int constants_wait(Java *j) {
  return class_waits(j) && constants_act(j, lookup(j->units, j->owner));
}
