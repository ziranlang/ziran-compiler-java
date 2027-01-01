/* ---- Methods with a body in an interface ----
 * The body is a static function beside the interface. Each class and lambda that
 * does not have the method itself gets one that calls this function. */

static const char *both_generics(Java *j, const char *first, const char *second) {
  if (!first || !*first) {
    return second;
  }
  return *second ? format(j, "%.*s, %s", (int)strlen(first) - 1, first, second + 1)
                 : first;
}

static const char *default_body(Java *j, Name *method) {
  return format(j, "%s.$default$%s", static_name(j, method->declaring),
                member_slot(j, method, 1));
}

/* What KIND has in place of METHOD: its own, an inherited, or a closer default. */
static Name *instead_of(Java *j, const char *kind, Name *method) {
  Name *found = NULL;
  collect_members(j, kind, method->name, 1, &found, 0);
  for (; found; found = found->next) {
    if (overrides(j, found, method)) {
      return found;
    }
  }
  return NULL;
}

static int uses_default(Java *j, Name *class, Name *method) {
  Name *other = instead_of(j, own_kind(j, class), method);
  if (!method->is_default || (other && !other->declaring->is_interface)) {
    return 0;
  }
  for (Name *i = class->interfaces; i; i = i->next) {
    other = instead_of(j, i->name, method);
    if (other && other->declaring != method->declaring &&
        subclass_of(j, other->declaring->name, method->declaring, 0)) {
      return 0;
    }
  }
  return 1;
}

/* Writes the head of METHOD and returns the values to pass on. */
static const char *inherited_head(Java *j, Name *method) {
  const char *values = "";
  int count = 0;
  write_word(j, format(j, "%s(", member_slot(j, method, 1)));
  for (Name *p = method->arguments; p; p = p->next, count++) {
    const char *rest = method->variadic && !p->next ? "..." : "";
    write_word(j, format(j, "%s%s$a%d", count ? "," : "", rest, count));
    callback_annotation(j, p->type);
    values = format(j, "%s, %s$a%d", values, rest, count);
  }
  write_word(j, ")");
  callback_annotation(j, method->type);
  return values;
}

static void call_default(Java *j, Name *method) {
  const char *values = inherited_head(j, method);
  write_word(j, format(j, "{ %s(%s.call(this%s) as any); }",
                       strcmp(method->type, "void") ? "return " : "",
                       default_body(j, method), values));
}

/* An abstract class may leave out methods of its interfaces. */
static void open_methods(Java *j) {
  Name *class = j->descriptor, *done = NULL;
  for (Name *i = class->interfaces; i; i = i->next) {
    Name *methods = NULL;
    collect_members(j, i->name, NULL, 1, &methods, 0);
    for (Name *m = methods; m; m = m->next) {
      if (m->is_static || m->is_default || m->declaring->prefix) {
        continue;
      }
      const Name *own = instead_of(j, own_kind(j, class), m);
      const char *slot = member_slot(j, m, 1);
      if (own && own->declaring->is_interface && !lookup(done, slot)) {
        declare(j, &done, slot, NULL, 0);
        write_word(j, "abstract");
        inherited_head(j, m);
        write_word(j, ";");
      }
    }
  }
}

static void inherit_defaults(Java *j) {
  Name *done = NULL;
  for (Name *i = j->descriptor->interfaces; i; i = i->next) {
    Name *methods = NULL;
    collect_members(j, i->name, NULL, 1, &methods, 0);
    for (Name *m = methods; m; m = m->next) {
      const char *slot = m->is_default ? member_slot(j, m, 1) : NULL;
      if (!slot || lookup(done, slot) || !uses_default(j, j->descriptor, m)) {
        continue;
      }
      declare(j, &done, slot, NULL, 0);
      call_default(j, m);
    }
  }
}

/* The same methods for the object that stands for a lambda. */
static void lambda_defaults(Java *j, const char *kind) {
  Name *methods = NULL;
  collect_members(j, kind, NULL, 1, &methods, 0);
  for (Name *m = methods; m; m = m->next) {
    if (m->is_default) {
      call_default(j, m);
      write_word(j, ",");
    }
  }
}

/* Interface.super.method(): the body that this class replaces. */
static const char *interface_call(Java *j) {
  Lexer look = j->l;
  lex_next(&look);
  if (!token_take(&look, ".") || !token_take(&look, "super") ||
      !token_take(&look, ".")) {
    return NULL;
  }
  const char *name = look.token.text;
  Name *class = class_of(j, j->l.token.text);
  for (Name *i = j->descriptor->interfaces; i; i = i->next) {
    if (!class || class_of(j, i->name) != class) {
      continue;
    }
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    next(j);
    int lambda, count = count_arguments(j, &lambda);
    Name *methods = NULL;
    collect_members(j, i->name, name, 1, &methods, 0);
    while (methods && !(methods->is_default && fits(methods, count))) {
      methods = methods->next;
    }
    if (!methods) {
      error(j, "the interface has no such method with a body");
    }
    return typed_call(j, i->name, name,
                      format(j, "%s.bind(this)", default_body(j, methods)));
  }
  return NULL;
}
