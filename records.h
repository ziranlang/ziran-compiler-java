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
  write_word(j, j->descriptor->constructors > 1
                    ? format(j, "$init%u(", names_count(j->descriptor->components))
                    : "constructor(");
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

/* The name of class NAME without the classes around it. */
static const char *simple_name(const char *name) {
  const char *last = name;
  for (const char *p = name; *p; p++) {
    if ((*p == '$' || *p == '.') && p[1]) {
      last = p + 1;
    }
  }
  return last;
}

/* Declares a method of a record that its source does not write. */
static int generated_method(Java *j, const char *name, const char *kind) {
  for (Name *m = lookup(j->members, name); m; m = lookup(m->next, name)) {
    if (m->is_method && !m->is_static &&
        names_count(m->arguments) == (unsigned)!strcmp(name, "equals")) {
      return 0;
    }
  }
  declare(j, &j->members, name, kind, 0);
  j->members->is_method = 1;
  j->members->access = 1 + 16;
  if (!strcmp(name, "equals")) {
    j->members->arity = 1;
    declare(j, &j->members->arguments, "value", "Object", 0);
  }
  return 1;
}

/* The methods of java.lang.Object, which go by the components of a record. */
static void record_methods(Java *j) {
  const Name *components = j->descriptor->components;
  write_word(j, "get '[[java:java.lang.Record]]'(): boolean { return true; }");
  if (generated_method(j, "toString", "String")) {
    write_word(j,
               format(j, "toString(): string { return '%s['", simple_name(j->owner)));
    for (const Name *c = components; c; c = c->next) {
      write_word(j, format(j, " + '%s%s=' + ", c == components ? "" : ", ", c->name));
      size_t start = j->length;
      write_word(j, format(j, "this.%s", c->base));
      number_text(j, start, c->type);
    }
    write_word(j, " + ']'; }");
  }
  if (generated_method(j, "hashCode", "int")) {
    write_word(j, "hashCode(): number { let hash = 0;");
    for (const Name *c = components; c; c = c->next) {
      j->objects = 1;
      write_word(j, "hash = (Math.imul(hash, 31) + $objectHash(");
      size_t start = j->length;
      write_word(j, format(j, "this.%s", c->base));
      convert(j, start, "Object", c->type);
      write_word(j, ")) | 0;");
    }
    write_word(j, "return hash; }");
  }
  if (generated_method(j, "equals", "boolean")) {
    write_word(j, format(j,
                         "equals(value: any): boolean { const other: any = value; "
                         "return other instanceof %s",
                         j->owner));
    for (const Name *c = components; c; c = c->next) {
      if (floating(c->type)) {
        j->wrappers = 1;
        write_word(j, format(j, "&& $boxCompare('Double', this.%s, other.%s) === 0",
                             c->base, c->base));
      } else if (numeric_rank(c->type) || !strcmp(c->type, "boolean") ||
                 !strcmp(c->type, "String") || !strcmp(c->type, "Integer") ||
                 !strcmp(c->type, "Boolean")) {
        write_word(j, format(j, "&& this.%s === other.%s", c->base, c->base));
      } else {
        j->objects = 1;
        write_word(j, format(j, "&& $objectEqual(this.%s, other.%s, false)", c->base,
                             c->base));
      }
    }
    write_word(j, "; }");
  }
}

/* The constructor that takes the components. */
static void canonical_member(Java *j) {
  declare(j, &j->members, "new", "void", 1);
  Name *made = j->members, **tail = &made->arguments;
  made->is_method = made->access = 1;
  made->steps = j->descriptor->constructors - 1;
  for (const Name *c = j->descriptor->components; c; c = c->next) {
    declare(j, tail, c->name, c->type, 0);
    tail = &(*tail)->next;
    made->arity++;
  }
  declare(j, &j->descriptor->arities, format(j, "%d", made->arity), NULL, 0);
}

/* Gives the record that constructor if its source writes none. */
static void implied_constructor(Java *j) {
  for (Name *n = lookup(j->members, "new"); n; n = lookup(n->next, "new")) {
    const Name *a = n->arguments, *c = j->descriptor->components;
    while (a && c && !strcmp(a->type, c->type)) {
      a = a->next;
      c = c->next;
    }
    if (!a && !c) {
      return;
    }
  }
  j->descriptor->implied = 1;
  j->descriptor->constructors += j->descriptor->constructors > 0;
  canonical_member(j);
}

static void record_members(Java *j) {
  for (Name *c = j->descriptor->components; c; c = c->next) {
    write_word(j, c->base);
    annotation(j, c->type);
    if (j->descriptor->constructors > 1) {
      /* A method of the class sets it then, which TypeScript does not see. */
      write_word(j, "=");
      default_value(j, c->type);
    }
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
  record_methods(j);
  if (j->descriptor->implied) {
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
    Name *own = named_member(j->members, methods[i].name, 1);
    declare(j, &j->members, methods[i].name, methods[i].kind, methods[i].is_static);
    Name *method = j->members;
    method->is_method = 1;
    if (i == 1 || i == 4) {
      method->arity = 1;
      method->signature = i == 1 ? "String" : j->owner;
      declare(j, &method->arguments, "value", method->signature, 0);
    }
    /* A method of the program with this name gets another one in the output. */
    for (Name *p = own; p; p = lookup(p->next, method->name)) {
      if (p->is_field) {
        continue;
      }
      method->overload = method->name;
      p->by_arity = p->arity != method->arity;
      p->overload = overload_name(j, p);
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
static int constants_wait(Java *j);
static size_t value_end(Java *j);
static void late_start(Java *j, const char *name, size_t end);

/* Each enum constant is a distinct instance, allocated once. A fresh array
 * from values() protects declaration order from writes by callers. */
static void enum_constants(Java *j) {
  unsigned ordinal = 0;
  Name *constants = NULL, **tail = &constants;
  const Name *unit = lookup(j->units, j->owner);
  int constructed = unit && unit->constructors,
      delay = j->normalized && constants_wait(j),
      late = j->normalized && !delay && constants_start_late(j);
  while (j->l.token.kind == TOK_NAME || token_is(&j->l, "@")) {
    Name *annotations = NULL, **last = &annotations;
    while (token_is(&j->l, "@")) {
      read_annotation(j, &last);
    }
    const char *key = identifier(j);
    declare(j, tail, key, j->owner, 1);
    tail = &(*tail)->next;
    declare(j, &j->members, key, j->owner, 1);
    j->members->is_field = 1;
    j->members->access = 1 + 8 + 16 + 16384;
    j->members->annotations = annotations;
    if (!j->normalized) {
      if (token_is(&j->l, "(")) {
        skip_balanced(j, "(", ")");
      }
      if (token_is(&j->l, "{")) {
        skip_body(j);
      }
    } else {
      if (late || delay) {
        write_word(j, format(j, "static %s: %s = null as any;", key, j->owner));
        if (late) {
          late_start(j, key, value_end(j));
        } else {
          write_word(j, format(j, "static $step%d() {", j->descriptor->steps++));
        }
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
      write_word(j, format(j, late || delay ? ", %u, '%s'); }" : ", %u, '%s');",
                           ordinal, key));
    }
    ordinal++;
    if (!take(j, ",")) {
      break;
    }
  }
  if (!token_is(&j->l, "}")) {
    expect(j, ";");
  }
  write_word(j, "get '[[java:java.lang.Enum]]'(): boolean { return true; }");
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
                    "if (name === null) throw new Error('NullPointerException: Name is "
                    "null'); throw new Error('IllegalArgumentException: No enum "
                    "constant %s.' + name); }",
                    j->owner, j->owner, j->owner, canonical_name(j, j->owner)));
  write_word(j, format(j, "static values(): %s[] { %s return $javaArray(%s, [",
                       j->owner, delay ? format(j, "%s.$initialize();", j->owner) : "",
                       class_object(j, format(j, "%s[]", j->owner))));
  for (Name *n = constants; n; n = n->next) {
    write_word(j, format(j, "%s.%s,", j->owner, n->name));
  }
  write_word(j, "]); }");
}
