/* Java creates an object with its final class before the constructor of the base
 * runs, so a method that this constructor calls may be an override. In such a class
 * the constructor only takes its arguments. The initializers and the bodies are
 * methods, which the class of the new object starts, from the base on. */

/* Remember the names of methods that run while an object is made. */
static void startup_calls(Java *j, Lexer look, size_t end) {
  int member = 0;
  while (look.token.kind != TOK_END && look.token.start < end) {
    int self = token_is(&look, "this");
    if (look.token.kind == TOK_NAME && !member && !token_is(&look, "new") &&
        !lookup(j->descriptor->startup, look.token.text)) {
      Lexer next = look;
      lex_next(&next);
      if (token_is(&next, "(")) {
        declare(j, &j->descriptor->startup, look.token.text, NULL, 0);
      }
    }
    member = token_is(&look, ".") || token_is(&look, "new");
    lex_next(&look);
    if (self && token_is(&look, ".")) {
      lex_next(&look);
      member = 0;
    }
  }
}

/* Remember the classes that the initializers of a class can use. */
static void static_uses(Java *j, Lexer look, size_t end) {
  for (; look.token.kind != TOK_END && look.token.start < end; lex_next(&look)) {
    if (look.token.kind == TOK_NAME && *look.token.text >= 'A' &&
        *look.token.text <= 'Z' &&
        !lookup(j->descriptor->static_names, look.token.text)) {
      declare(j, &j->descriptor->static_names, look.token.text, NULL, 0);
    }
  }
}

static void base_constructor(Java *j);

static Name *source_base_class(Java *j, Name *class) {
  Name *base =
      class->base ? class_of(class->home ? class->home : j, class->base) : NULL;
  return base && !base->prefix ? base : NULL;
}

/* Whether the constructor of CLASS calls a method that a subclass can replace. */
static int calls_overridable(Java *j, Name *class) {
  for (Name *call = class->startup; call; call = call->next) {
    Name *own = lookup(class->members, call->name);
    while (own && !own->is_method) {
      own = lookup(own->next, call->name);
    }
    if (own) {
      for (; own; own = lookup(own->next, call->name)) {
        if (own->is_method && !own->is_static && !own->is_private && !own->is_final) {
          return 1;
        }
      }
      continue;
    }
    Name *found = class->base ? find_member(class->home ? class->home : j, class->base,
                                            call->name, 1)
                              : NULL;
    if (found && !found->is_static && !found->is_private && !found->is_final) {
      return 1;
    }
  }
  return 0;
}

/* The bound base of CLASS, if its constructor calls methods of the new object. It
 * then also waits: $later of the base comes before super and $begin of the object is
 * the start of the base. */
static Name *bound_start(Java *j, Name *class) {
  Name *base =
      class->base ? class_of(class->home ? class->home : j, class->base) : NULL;
  return base && base->calls_replaceable ? base : NULL;
}

static void bound_later(Java *j) {
  Name *base = bound_start(j, j->descriptor);
  if (base) {
    write_word(j, format(j, "(%s as any).$later?.();", library_value(j, base)));
  }
}

static int starts_late(Java *j, Name *class) {
  if (!class->start_order) {
    Name *unit = lookup(j->units, class->name);
    unit = unit ? unit : class;
    Name *base = source_base_class(j, unit);
    int direct = 0;
    class->start_order = 1;
    if (!unit->prefix && !unit->is_enum && !unit->is_record && !unit->is_interface &&
        !throwable_base(j, unit, &direct) &&
        ((base && starts_late(j, base)) || bound_start(j, unit) ||
         (!unit->is_final && calls_overridable(j, unit)))) {
      class->start_order = 2;
    }
  }
  return class->start_order == 2;
}

static int late_base(Java *j) {
  Name *base = source_base_class(j, j->descriptor);
  return base && starts_late(j, base);
}

static const char *take_later(Java *j, Name *class) {
  return starts_late(j, class)
             ? "const $later = $args[0] === '$later'; if ($later) $args.shift();"
             : "";
}

/* The end of a constructor: the class of the object itself starts all bodies. */
static const char *start_now(Java *j, Name *class) {
  return format(j, "if (!$later) this.$start$%s();", class->name);
}

/* A constructor that the program leaves out. */
static void late_constructor(Java *j) {
  Name *class = j->descriptor;
  write_word(j, format(j, "constructor(...$args: any[]) { %s", take_later(j, class)));
  if (class->outer) {
    write_word(j, "const $enclosing = $args.shift();");
    if (class->base) {
      write_word(j, format(j, "%s.$enclosing = $enclosing;", j->owner));
    }
  }
  if (class->base) {
    base_constructor(j);
  }
  if (class->outer) {
    write_word(j, "this.$outer = $enclosing;");
  }
  write_word(j, format(j, "%s }", start_now(j, class)));
}

/* Written at the end of a class, when all of its initializers are known. */
static void start_method(Java *j) {
  Name *class = j->descriptor;
  write_word(j, format(j, "$start$%s(): void {", class->name));
  if (late_base(j)) {
    write_word(j, format(j, "this.$start$%s();", source_base_class(j, class)->name));
  } else if (bound_start(j, class)) {
    write_word(j, "(this as any).$begin?.();");
  }
  for (int i = 0; i < class->stages; i++) {
    write_word(j, format(j, "this.$stage$%s$%d();", class->name, i));
  }
  if (class->bodies) {
    write_word(j,
               format(j,
                      "const $then = this.$then$%s; for (let i = $then.length; i--;) "
                      "{ const $own = $then[i]; %s }",
                      class->name, class->bodies));
  }
  write_word(j, "}");
}

static const char *next_stage(Java *j) {
  return format(j, "$stage$%s$%d() {", j->descriptor->name, j->descriptor->stages++);
}
