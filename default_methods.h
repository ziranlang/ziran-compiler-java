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
  Name *class = method->declaring;
  return class->prefix ? format(j, "(%s as any).$default$%s", library_value(j, class),
                                method->name)
                       : format(j, "%s.$default$%s", static_name(j, class),
                                member_slot(j, method, 1));
}

/* A bound library has the body beside its interface too, one for a name. */
static int has_library_body(const Name *method) {
  return method->declaring->prefix && method->declaring->is_interface &&
         !method->is_abstract && !method->is_static;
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

/* Whether the class has a method of this name itself or from a base class. */
static int instead_by_class(Java *j, Name *class, Name *method) {
  Name *found = NULL;
  collect_members(j, own_kind(j, class), method->name, 1, &found, 0);
  while (found && found->declaring->is_interface) {
    found = found->next;
  }
  return found != NULL;
}

static int library_default(Java *j, Name *method) {
  return has_library_body(method) && !instead_by_class(j, j->descriptor, method);
}

/* Whether an interface below that of METHOD has another default in its place, such as
 * forEachRemaining(IntConsumer) for forEachRemaining(Consumer). */
static int covered_default(Java *j, Name *methods, Name *method, const char *slot) {
  for (Name *m = methods; m; m = m->next) {
    if (m->is_default && m->declaring != method->declaring &&
        !strcmp(m->name, method->name) && !strcmp(member_slot(j, m, 1), slot) &&
        subclass_of(j, m->declaring->name, method->declaring, 0)) {
      return 1;
    }
  }
  return 0;
}

static void inherit_defaults(Java *j) {
  Name *done = NULL;
  for (Name *i = j->descriptor->interfaces; i; i = i->next) {
    Name *methods = NULL;
    collect_members(j, i->name, NULL, 1, &methods, 0);
    for (Name *m = methods; m; m = m->next) {
      if (!lookup(done, m->name) && library_default(j, m)) {
        declare(j, &done, m->name, NULL, 0);
        write_word(
            j, format(j, "%s(...given: any[]): any { return %s.apply(this, given); }",
                      m->name, default_body(j, m)));
        continue;
      }
      const char *slot = m->is_default ? member_slot(j, m, 1) : NULL;
      if (!slot || lookup(done, slot) || covered_default(j, methods, m, slot) ||
          !uses_default(j, j->descriptor, m)) {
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
    while (methods && !((methods->is_default || has_library_body(methods)) &&
                        fits(methods, count))) {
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

/* ---- Loops over the objects of a library ----
 * An iterator of a bound library has no forEachRemaining(), and a collection of it has
 * no forEach(). Both loop here if the object does not do it itself. */

static const char loop_support[] =
    "function $eachRemaining(it: any): (f: any) => void { return (f: any) => { "
    "if (f === null) throw new Error('NullPointerException'); "
    "if (typeof it.forEachRemaining === 'function') it.forEachRemaining(f); "
    "else while (it.hasNext()) f.accept(it.next()); }; } "
    "function $each(all: any): (f: any) => void { return (f: any) => { "
    "if (f === null) throw new Error('NullPointerException'); "
    "if (typeof all.forEach === 'function') all.forEach(f); "
    "else { const it = all.iterator(); while (it.hasNext()) f.accept(it.next()); } "
    "}; } ";

static int loops_itself(const Name *class, const Name *method) {
  return method->is_default &&
         (!strcmp(method->name, "forEachRemaining")
              ? !strcmp(class->name, "Iterator")
              : !strcmp(method->name, "forEach") && !strcmp(class->name, "Iterable"));
}

/* A call of one of the two on a value of KIND, which is written from START. */
static const char *loop_method(Java *j, size_t start, const char *kind,
                               const char *name) {
  int remaining = !strcmp(name, "forEachRemaining");
  if (!remaining && strcmp(name, "forEach")) {
    return NULL;
  }
  Name *own = find_member(j, kind, name, 1);
  const char *action = NULL;
  if (own && remaining) {
    /* An iterator of numbers has two: one for the numbers and one for their objects. */
    Name *all = NULL;
    collect_members(j, kind, name, 1, &all, 0);
    for (; all; all = all->next) {
      if (strcmp(all->declaring->name, own->declaring->name)) {
        return NULL;
      }
    }
  }
  if (own) {
    action = loops_itself(own->declaring, own->original) ? own->arguments->type : NULL;
  } else if (!remaining) {
    Name *cursor = find_member(j, kind, "iterator", 1);
    Name *next = cursor ? find_member(j, cursor->type, "next", 1) : NULL;
    action = next ? format(j, "java.util.function.Consumer<%s>", next->type) : NULL;
  }
  if (!action) {
    return NULL;
  }
  j->loops = 1;
  wrap(j, start, remaining ? "$eachRemaining(" : "$each(", ")");
  expect(j, "(");
  write_word(j, "(");
  if (lambda_parameters(j) == LAMBDA_NONE) {
    operation(j, 2);
  } else {
    expression(j, action);
  }
  expect(j, ")");
  write_word(j, ")");
  return "void";
}
