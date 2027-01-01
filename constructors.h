/* Java picks a constructor by the types of its arguments, and it may start with a call
 * of another one. JavaScript has one constructor per class, so a class with several
 * of them gets a constructor that first finds the wanted one. A call names it where
 * the number of arguments does not. */

/* What a call passes for the instance around an inner class. Its field is the first
 * to be set, as the other fields may read it. */
static const char *enclosing_argument(Java *j, Name *class, const char *instance) {
  if (class->prefix) {
    return instance;
  }
  const char *name = class->home ? library_value(j, class) : class->name;
  return format(j, "(%s.$enclosing = %s)", name, instance);
}

static int same_arity(const Name *class, const Name *constructor) {
  for (Name *n = lookup(class->members, "new"); n; n = lookup(n->next, "new")) {
    if (n != constructor &&
        (n->arity < 0 || constructor->arity < 0 || n->arity == constructor->arity)) {
      return 1;
    }
  }
  return 0;
}

static int shared_arity(const Name *class) {
  for (Name *n = lookup(class->members, "new"); n; n = lookup(n->next, "new")) {
    if (same_arity(class, n)) {
      return 1;
    }
  }
  return 0;
}

static int finds_constructor(Java *j, Name *class) {
  return !class->is_record &&
         ((class->constructors && starts_late(j, class)) ||
          (class->constructors > 1 &&
           (class->base || class->outer || class->delegates || shared_arity(class))));
}

static size_t open_bracket(Java *j, size_t at) {
  while (at < j->length && j->buffer[at] != '(') {
    at++;
  }
  return at;
}

/* Whether an argument of a constructor can need another form than it has. */
static int changes_arguments(Java *j, Name *class) {
  for (Name *n = lookup(members_of(j, class), "new"); n; n = lookup(n->next, "new")) {
    for (const Name *p = n->arguments; p; p = p->next) {
      Name *of = class_of(j, p->type);
      if (number_class(j, p->type) || any_kind(j, p->type) ||
          holds_number(j, p->type) || lookup(class->parameters, p->type) ||
          (j->libraries && of && !of->prefix && of->home)) {
        return 1;
      }
    }
  }
  return 0;
}

/* Write the arguments of a constructor call. Returns how many were added. */
static int construct(Java *j, const char *kind, const char *instance) {
  Name *class = class_of(j, kind);
  size_t start = j->length;
  int lambda, count = count_arguments(j, &lambda), added = 0;
  const char *first = "";
  j->factory = NULL;
  if (!class || (!class->prefix && !lambda && !shared_arity(class) &&
                 !changes_arguments(j, class))) {
    j->outside_call = lookup(j->outside_types, kind) != NULL;
    argument_list(j, NULL);
  } else {
    j->chosen = NULL;
    typed_call(j, kind, "new", "");
    j->factory = class->prefix ? j->factory : NULL;
    if (!class->prefix && j->chosen && same_arity(class, j->chosen)) {
      first = format(j, "'$new %d'", j->chosen->steps);
      added++;
    }
  }
  if (instance && class) {
    first = format(j, "%s%s%s", enclosing_argument(j, class, instance),
                   *first ? ", " : "", first);
    added++;
  }
  if (*first) {
    wrap(j, open_bracket(j, start) + 1, format(j, "%s%s", first, count ? ", " : ""),
         "");
  }
  return added;
}

/* The arguments for the base constructor, whose call a program may leave out.
 * Returns their number. */
static int base_arguments(Java *j) {
  Name *base = class_of(j, j->descriptor->base);
  const char *instance = !base || !(base->outer || base->encloser) ? NULL
                         : j->descriptor->outer                    ? "$enclosing"
                         : base->outer ? outer_instance(j, base->outer)
                                       : bound_instance(j, base);
  if (token_is(&j->l, "super") && after(j, "(")) {
    next(j);
    int lambda, count = count_arguments(j, &lambda);
    count += construct(j, j->descriptor->base, instance);
    expect(j, ";");
    return count;
  }
  write_word(j,
             format(j, "(%s)", instance ? enclosing_argument(j, base, instance) : ""));
  return instance != NULL;
}

static int explicit_constructor(Java *j) {
  return (token_is(&j->l, "super") || token_is(&j->l, "this")) && after(j, "(");
}

static const char *constructor_body(Java *j, int ordinal) {
  return format(j, "$init$%s$%d", j->owner, ordinal);
}

/* Turn the arguments written since AT into an array. */
static void argument_array(Java *j, size_t at, const char *name) {
  size_t end = j->length;
  while (j->buffer[--end] != ')') {
  }
  j->buffer[end] = ']';
  j->buffer[open_bracket(j, at)] = '[';
  wrap(j, at, format(j, "%s = ", name), ";");
}

/* One constructor up to its own statements, which are a method of the class.
 * Returns the call of that method. */
static const char *constructor_start(Java *j, Lexer start, int ordinal, int *width) {
  Name *locals = j->locals;
  const char *names = "", *values = "";
  j->l = start;
  j->consumed = start.token.start;
  identifier(j);
  expect(j, "(");
  write_word(j, format(j, "if ($new === %d) {", ordinal));
  for (int i = 0; !take(j, ")"); i++) {
    take(j, ",");
    take(j, "final");
    const char *kind = signature_type(j);
    int variadic = take(j, "...");
    const char *key = identifier(j);
    kind = bracketed(j, variadic ? format(j, "%s[]", kind) : kind);
    key = declare_local(j, key, kind);
    write_word(j, format(j, "const %s: %s = $args%s%d%s;", key, storage_type(j, kind),
                         variadic ? ".slice(" : "[", i, variadic ? ")" : "]"));
    names = format(j, "%s, %s", names, key);
    values = format(j, "%s%s%s$own[%d]", values, i ? ", " : "", variadic ? "..." : "",
                    i + 1);
  }
  while (!take(j, "{")) {
    next(j);
  }
  size_t at = j->length;
  if (token_is(&j->l, "this") && after(j, "(")) {
    next(j);
    at = j->length;
    j->chosen = NULL;
    typed_call(j, own_kind(j, j->descriptor), "new", "");
    if (!j->chosen) {
      error(j, "unknown constructor");
    }
    argument_array(j, at, "$args");
    write_word(j, format(j, "$then.push([%d%s]); $new = %d; continue; }", ordinal,
                         names, j->chosen->steps));
  } else {
    if (j->descriptor->base) {
      int count = base_arguments(j);
      *width = count > *width ? count : *width;
      argument_array(j, at, "$super");
    }
    write_word(j, format(j, "$then.push([%d%s]); break; }", ordinal, names));
  }
  j->locals = locals;
  return format(j, "if ($own[0] === %d) this.%s(%s);", ordinal,
                constructor_body(j, ordinal), values);
}

static void find_constructor(Java *j) {
  Java scope = *j;
  Name *class = j->descriptor;
  int late = starts_late(j, class);
  write_word(j, format(j, "constructor(...$args: any[]) { %s", take_later(j, class)));
  if (class->outer) {
    write_word(j, "const $enclosing = $args.shift();");
    if (class->base) {
      write_word(j, format(j, "%s.$enclosing = $enclosing;", j->owner));
    }
  }
  write_word(j,
             "let $new = typeof $args[0] === 'string' && $args[0].startsWith('$new ') "
             "? Number($args.shift().slice(5)) :");
  const char *other = "-1", *bodies = "";
  for (Name *n = lookup(j->members, "new"); n; n = lookup(n->next, "new")) {
    if (n->arity < 0) {
      other = format(j, "%d", n->steps);
    } else {
      write_word(j, format(j, "$args.length === %d ? %d :", n->arity, n->steps));
    }
  }
  write_word(j, format(j,
                       "%s; const $then: any[][] = []; let $super: any = []; "
                       "for (;;) {",
                       other));
  int ordinal = 0, width = 0;
  j->locals = class->captures;
  for (Deferred *d = class->starts; d; d = d->next) {
    bodies =
        format(j, "%s %s", bodies, constructor_start(j, d->start, ordinal++, &width));
  }
  write_word(j, "throw new Error('NoSuchMethodError'); }");
  if (class->base) {
    const char *tuple = "";
    for (int i = 0; i < width; i++) {
      tuple = format(j, "%s%sany", tuple, i ? ", " : "");
    }
    const char *later = late_base(j) ? "'$later', " : "";
    bound_later(j);
    write_word(j, width ? format(j, "super(%s...($super as [%s]));", later, tuple)
                        : format(j, "super(%.*s);", *later ? 8 : 0, later));
  }
  if (class->outer) {
    write_word(j, "this.$outer = $enclosing;");
  }
  if (late) {
    class->bodies = bodies;
    write_word(j, format(j, "this.$then$%s = $then; %s } $then$%s: any[][] = [];",
                         class->name, start_now(j, class), class->name));
  } else {
    write_word(j, format(j,
                         "for (let i = $then.length; i--;) { const $own = $then[i]; %s "
                         "} }",
                         bodies));
  }
  j->l = scope.l;
  j->consumed = scope.consumed;
  j->last = scope.last;
  j->locals = scope.locals;
}

static void base_constructor(Java *j) {
  if (starts_late(j, j->descriptor)) {
    bound_later(j);
  }
  size_t at = j->length;
  write_word(j, "super");
  int count = base_arguments(j);
  if (late_base(j)) {
    wrap(j, open_bracket(j, at) + 1, count ? "'$later', " : "'$later'", "");
  }
  write_word(j, ";");
}

/* Whether a constructor of BASE, a class of a library, takes other objects there than
 * Java code has. */
static int crosses_constructor(Java *j, Name *base) {
  for (Name *m = members_of(j, base); m; m = m->next) {
    if (!strcmp(m->name, "new") && crosses_library(j, m)) {
      return 1;
    }
  }
  return 0;
}

/* Written in a constructor after its opening brace. */
static void constructor_prologue(Java *j) {
  Name *class = j->descriptor, *base = class->base ? class_of(j, class->base) : NULL;
  if (finds_constructor(j, class)) {
    if (explicit_constructor(j)) {
      /* A lambda in the call can have statements of its own. */
      for (int depth = 0; depth || !take(j, ";"); next(j)) {
        depth += token_is(&j->l, "{");
        depth -= token_is(&j->l, "}");
      }
    }
  } else if (base && !base->prefix && !token_is(&j->l, "this") &&
             (base->outer || (shared_arity(base) && token_is(&j->l, "super")))) {
    base_constructor(j);
  } else if (base &&
             (base->encloser || (token_is(&j->l, "super") &&
                                 (changes_arguments(j, base) ||
                                  (base->prefix && crosses_constructor(j, base)))))) {
    base_constructor(j);

  } else if (!class->base && token_is(&j->l, "super") && after(j, "(")) {
    /* super() without extends calls the constructor of Object, which does nothing. */
    for (int i = 0; i < 4; i++) {
      next(j);
    }
  }
}
