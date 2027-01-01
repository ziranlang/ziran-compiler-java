/* Components have a storage slot and a separately callable accessor. Keep
 * storage names distinct so that ordinary Java field and method syntax can
 * refer to the same component. */
static void record_header(Java *j) {
  Name **tail = &j->descriptor->components;
  expect(j, "(");
  while (!token_is(&j->l, ")")) {
    const char *kind = type(j), *name = identifier(j);
    if (lookup(j->descriptor->components, name)) {
      error(j, "duplicate component");
    }
    declare(j, tail, name, kind, 0);
    (*tail)->base = format(j, "$component$%s", name);
    tail = &(*tail)->next;
    if (!take(j, ",")) {
      break;
    }
  }
  expect(j, ")");
}

static void canonical_constructor(Java *j, int compact) {
  Name *scope = j->locals;
  write_word(j, "constructor(");
  for (Name *c = j->descriptor->components; c; c = c->next) {
    write_word(j, c->name);
    annotation(j, c->type);
    if (c->next) {
      write_word(j, ",");
    }
    declare(j, &j->locals, c->name, c->type, 0);
  }
  write_word(j, ") {");
  if (compact) {
    block(j);
  }
  for (Name *c = j->descriptor->components; c; c = c->next) {
    write_word(j, format(j, "this.%s = %s;", c->base, c->name));
  }
  write_word(j, "}");
  j->locals = scope;
}

static void record_members(Java *j) {
  for (Name *c = j->descriptor->components; c; c = c->next) {
    write_word(j, c->base);
    annotation(j, c->type);
    write_word(j, ";");
    if (!lookup(j->members, c->name)) {
      write_word(j, c->name);
      write_word(j, "()");
      annotation(j, c->type);
      write_word(j, format(j, "{ return this.%s; }", c->base));
    }
    declare(j, &j->members, c->name, c->type, 0);
    j->members->base = c->base;
  }
  if (!j->descriptor->constructors) {
    canonical_constructor(j, 0);
  }
}

/* Methods that every enumeration has, for the kinds of their results. */
static void enum_methods(Java *j) {
  const struct {
    const char *name, *kind;
    int is_static;
  } methods[] = {{"values", format(j, "%s[]", j->owner), 1},
                 {"valueOf", j->owner, 1},
                 {"ordinal", "int", 0},
                 {"name", "String", 0},
                 {"compareTo", "int", 0}};

  for (size_t i = 0; i < sizeof methods / sizeof *methods; i++) {
    declare(j, &j->members, methods[i].name, methods[i].kind, methods[i].is_static);
    j->members->is_method = 1;
    if (i == 1 || i == 4) {
      j->members->arity = 1;
      declare(j, &j->members->arguments, "value", i == 1 ? "String" : j->owner, 0);
    }
  }
}

static void skip_balanced(Java *j, const char *open, const char *close) {
  int depth = 0;
  do {
    depth += token_is(&j->l, open);
    depth -= token_is(&j->l, close);
    next(j);
  } while (depth && j->l.token.kind != TOK_END);
}

static int constants_start_late(Java *j);
static size_t value_end(Java *j);
static void late_start(Java *j, const char *name, size_t end);

/* Each enum constant is a distinct instance, allocated once. A fresh array
 * from values() protects declaration order from writes by callers. */
static void enum_constants(Java *j) {
  unsigned ordinal = 0;
  Name *constants = NULL, **tail = &constants;
  const Name *unit = lookup(j->units, j->owner);
  int constructed = unit && unit->constructors,
      late = j->normalized && constants_start_late(j);
  while (j->l.token.kind == TOK_NAME) {
    const char *key = identifier(j);
    declare(j, tail, key, j->owner, 1);
    tail = &(*tail)->next;
    declare(j, &j->members, key, j->owner, 1);
    j->members->is_field = 1;
    j->members->access = 1 + 8 + 16 + 16384;
    if (!j->normalized) {
      if (token_is(&j->l, "(")) {
        skip_balanced(j, "(", ")");
      }
      if (token_is(&j->l, "{")) {
        skip_body(j);
      }
    } else {
      if (late) {
        write_word(j, format(j, "static %s: %s = null as any;", key, j->owner));
        late_start(j, key, value_end(j));
        write_word(j, format(j, "%s.%s =", j->owner, key));
      } else {
        write_word(j, format(j, "static %s =", key));
      }
      write_word(j, format(j,
                           "((e: any, i: number, n: string): %s => { e.$ordinal = i; "
                           "e.$name = n; return e; })(",
                           j->owner));
      size_t at = j->length;
      int lambda = 0, arity = 0;
      if (token_is(&j->l, "(")) {
        arity = count_arguments(j, &lambda);
        arity += construct(j, j->owner, NULL);
      } else {
        write_word(j, "()");
      }
      if (take(j, "{")) {
        const char *values = piece(j, j->buffer + at, j->length - at);
        j->length = at;
        write_word(j, "new (");
        class_declaration(j, NULL, 1, j->owner, arity);
        write_word(j, ")");
        write_word(j, values);
      } else {
        wrap(j, at, format(j, "new %s", j->owner), "");
      }
      write_word(j, format(j, late ? ", %u, '%s'); }" : ", %u, '%s');", ordinal, key));
    }
    ordinal++;
    if (!take(j, ",")) {
      break;
    }
  }
  if (!token_is(&j->l, "}")) {
    expect(j, ";");
  }
  write_word(j, "$ordinal: number = 0; $name: string = ''; ordinal(): number { return "
                "this.$ordinal; } name(): string { return this.$name; } equals(other: "
                "unknown): boolean { return this === other; }");
  if (!constructed) {
    write_word(j, "constructor() {}");
  }
  if (!unit || !lookup(unit->members, "toString")) {
    write_word(j, "toString(): string { return this.$name; }");
  }
  write_word(j,
             format(j,
                    "compareTo(other: %s): number { return this.$ordinal - "
                    "other.$ordinal; } static valueOf(name: string): %s { for (const "
                    "value of %s.values()) if (value.$name === name) return value; "
                    "throw new Error('IllegalArgumentException'); }",
                    j->owner, j->owner, j->owner));
  write_word(j, format(j, "static values(): %s[] { return $javaArray(%s, [", j->owner,
                       class_object(j, format(j, "%s[]", j->owner))));
  for (Name *n = constants; n; n = n->next) {
    write_word(j, format(j, "%s.%s,", j->owner, n->name));
  }
  write_word(j, "]); }");
}
