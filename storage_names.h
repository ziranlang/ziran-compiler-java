/* ---- Property names of fields and methods ---- */

/* Whether NAME is a property that the objects of an exception class have already. */
static int error_property(Java *j, Name *class, const char *name) {
  static const char *const names[] = {
      "name",     "message",          "stack",           "cause", "typeName",
      "baseName", "suppressedErrors", "causeInitialized"};
  int direct;
  for (size_t i = 0; i < sizeof(names) / sizeof(*names); i++) {
    if (!strcmp(name, names[i])) {
      return throwable_base(j, class, &direct) != NULL;
    }
  }
  return 0;
}

/* The name of a field in its object. Java keeps a field apart from a method of the
 * same name and from all fields of the base classes. */
static const char *field_storage(Java *j, Name *class, const Name *field) {
  const char *name = field->name;
  const Name *other = named_member(class->members, name, 1);
  int shared = (other && other->is_method) ||
               (!field->is_static && error_property(j, class, name));
  for (Name *base = class; !shared && !field->is_static && base->base;) {
    base = class_of(j, seen_kind(j, base, base->base));
    if (!base) {
      break;
    }
    shared = base->prefix != NULL;
    for (Name *m = shared ? NULL : lookup(base->members, name); m;
         m = lookup(m->next, name)) {
      shared |= !m->is_static;
    }
  }
  if (!shared && !field->is_static) {
    /* A method with a body that the class takes from an interface. */
    Name *taken = NULL;
    collect_members(j, own_kind(j, class), name, 1, &taken, 0);
    for (; taken; taken = taken->next) {
      shared |= taken->is_default;
    }
  }
  return shared ? format(j, "%s$%s", name, class->name) : name;
}

static int primitive_kind(const char *kind) {
  return numeric_rank(kind) || !strcmp(kind, "boolean");
}

/* Whether KIND is a type of its own and not a variable, which can stand for others. */
static int known_type(Java *j, const char *kind) {
  kind = piece(j, kind, strcspn(kind, "["));
  return primitive_kind(kind) || !strcmp(kind, "String") || class_of(j, kind) ||
         function_name(kind);
}

/* Whether two spellings, perhaps of different sources, name one class. */
static int same_class(Java *j, const char *left, const char *right) {
  if (left[strlen(left) - 1] == ']' || right[strlen(right) - 1] == ']') {
    return 0;
  }
  const Name *a = class_of(j, left), *b = class_of(j, right);
  return a && b &&
         (a == b || (a->home && b->home && a->home->l.source == b->home->l.source &&
                     !strcmp(a->name, b->name)));
}

/* Whether two methods of one name have the same parameters, as far as their types tell.
 */
static int overrides(Java *j, Name *a, Name *b) {
  if (counted(a) || counted(b)) {
    return a->arity == b->arity;
  }
  for (a = a->arguments, b = b->arguments; a && b; a = a->next, b = b->next) {
    size_t n = strcspn(a->type, "<"), m = strcspn(b->type, "<");
    const char *left = piece(j, a->type, n), *right = piece(j, b->type, m);
    if (!strcmp(left, right) || same_class(j, left, right)) {
      continue;
    }
    if (known_type(j, left) && known_type(j, right)) {
      return 0;
    }
    if (primitive_kind(left) != primitive_kind(right)) {
      return 0;
    }
  }
  return !a && !b;
}

/* Whether the property NAME of a library stands for other methods than METHOD. */
static int shares_property(Java *j, Name *methods, const Name *method,
                           const char *name) {
  for (Name *m = methods; m; m = m->next) {
    const char *slot = m->is_static ? "" : member_slot(j, m, 1);
    const Name *known = m->original ? m->original : m;
    if (known->reached ? !strcmp(known->reached, name)
                       : !strcmp(slot, name) && !overrides(j, m, (Name *)method)) {
      return 1;
    }
  }
  return 0;
}

/* Whether objects of a library base of CLASS have a field of this name. */
static int library_has_field(Java *j, Name *class, const char *name) {
  while (class && class->base) {
    class = class_of(j, seen_kind(j, class, class->base));
    if (!class || !class->prefix) {
      continue;
    }
    for (Name *m = lookup(members_of(j, class), name); m; m = lookup(m->next, name)) {
      if (!m->is_method && !m->is_static) {
        return 1;
      }
    }
    size_t length = strlen(name);
    for (const char *at = class->hidden; at && (at = strstr(at, name)); at += length) {
      if (at[-1] == ' ' && (!at[length] || at[length] == ' ')) {
        return 1;
      }
    }
  }
  return 0;
}

/* A property only for this class. A field of the same name has the same mark without
 * "of", so both can be there. */
static const char *method_storage(Java *j, const Name *class, const char *name) {
  return format(j, "%s$of$%s", name, class->name);
}

static int crosses_library(Java *j, Name *method);
static const char *given_entry(Java *j, const char *kind);
static const char *taken_entry(Java *j, const char *kind);

/* The property that holds a method: the one of the method that it overrides. */
static const char *method_slot(Java *j, Name *class, Name *method) {
  Name *known = method->original ? method->original : method;
  if (known->slot) {
    return known->slot;
  }
  const char *slot = method->overload ? method->overload : method->name;
  Name *own = method->original ? method : member_view(j, class, class->name, method);
  known->slot = slot;
  Name *from = NULL;
  declare(j, &from, class->base ? class->base : "", NULL, 0);
  from->next = class->interfaces;
  int hides = 0;
  for (Name *parent = method->is_static ? NULL : from; parent; parent = parent->next) {
    Name *found = NULL;
    if (*parent->name) {
      collect_members(j, seen_kind(j, class, parent->name), method->name, 1, &found, 0);
    }
    for (Name *all = found; found; found = found->next) {
      if (found->is_static) {
        continue;
      }
      const char *other = member_slot(j, found, 1);
      if (overrides(j, found, own) && !found->is_private) {
        if (!class->is_interface &&
            (shares_property(j, all, own, other) ||
             (found->declaring->prefix && crosses_library(j, found)))) {
          known->reached = other;
          return known->slot = method_storage(j, class, slot);
        }
        return known->slot = other;
      }
      hides |= !strcmp(other, slot);
    }
  }
  hides = hides || (!method->is_static && (library_has_field(j, class, slot) ||
                                           error_property(j, class, slot)));
  return known->slot = hides ? method_storage(j, class, slot) : slot;
}

/* ---- Overloads of a library ----
 * A library has one property for the overloads of a method. A class that overrides one
 * of them gives the property a method that chooses by the arguments. */

/* Whether a call that suits A suits B as well. */
static int narrower(Java *j, const Name *a, Name *b) {
  const Name *p = a->arguments;
  for (const Name *q = b->arguments; p && q; p = p->next, q = q->next) {
    if (!accepts(j, b, q->type, p->type)) {
      return 0;
    }
  }
  return !p && !b->variadic && a->arity == b->arity;
}

static const char *argument_test(Java *j, const char *kind, int index) {
  const char *plain = piece(j, kind, strcspn(kind, "<"));
  int number = numeric_rank(kind) != 0, array = kind[strlen(kind) - 1] == ']';
  if (number && !strcmp(kind, "long") && big_longs(j)) {
    return format(j, " && (typeof $a[%d] === 'number' || typeof $a[%d] === 'bigint')",
                  index, index);
  }
  if (number) {
    return format(j, " && typeof $a[%d] === 'number'", index);
  }
  if (!array && strcmp(plain, "String") && strcmp(plain, "boolean") &&
      (!strcmp(plain, "Object") || !class_of(j, plain) || function_type(plain))) {
    return "";
  }
  return format(j, " && %s((value: unknown) => %s)($a[%d])%s",
                strcmp(plain, "boolean") ? format(j, "($a[%d] === null || ", index)
                                         : "",
                type_test(j, kind), index, strcmp(plain, "boolean") ? ")" : "");
}

/* Whether the number of arguments leaves the choice between METHOD and another one. */
static int shares_count(Java *j, Name *class, Name *method) {
  Name *from = NULL;
  declare(j, &from, class->base ? class->base : "", NULL, 0);
  from->next = class->interfaces;
  for (; from; from = from->next) {
    Name *found = NULL;
    if (*from->name) {
      collect_members(j, seen_kind(j, class, from->name), method->name, 1, &found, 0);
    }
    for (; found; found = found->next) {
      if (!found->is_static && !overrides(j, found, method) &&
          (method->variadic || fits(found, method->arity))) {
        return 1;
      }
    }
  }
  return 0;
}

static void library_overloads(Java *j) {
  Name *class = j->descriptor;
  for (Name *m = j->members; m; m = m->next) {
    const char *name = m->is_method ? m->reached : NULL;
    for (Name *other = j->members; name && other != m; other = other->next) {
      if (other->is_method && other->reached && !strcmp(other->reached, name)) {
        name = NULL;
      }
    }
    if (!name) {
      continue;
    }
    write_word(j, format(j, "%s(...$a: any[]): any {", name));
    Name *left = NULL;
    for (Name *own = m; own; own = own->next) {
      if (own->is_method && own->reached && !strcmp(own->reached, name)) {
        declare(j, &left, own->slot, NULL, 0);
        left->original = own;
      }
    }
    while (left) {
      Name **best = &left;
      for (Name **at = &left->next; *at; at = &(*at)->next) {
        if (narrower(j, (*at)->original, (*best)->original)) {
          best = at;
        }
      }
      Name *own = (*best)->original;
      *best = (*best)->next;
      const char *tests =
          own->variadic ? format(j, "$a.length >= %d", names_count(own->arguments) - 1)
                        : format(j, "$a.length === %d", own->arity);
      int index = 0, last = own->variadic;
      const Name *p = shares_count(j, class, own) ? own->arguments : NULL;
      for (; p && (!last || p->next); p = p->next) {
        tests = format(j, "%s%s", tests, argument_test(j, p->type, index++));
      }
      const char *values = "...$a", *given = given_entry(j, own->type);
      if (!own->variadic && crosses_library(j, own)) {
        values = "";
        index = 0;
        for (p = own->arguments; p; p = p->next, index++) {
          const char *taken = taken_entry(j, p->type);
          values = format(j, "%s%s%s$a[%d]%s", values, index ? "," : "",
                          taken ? taken : "", index, taken ? ")" : "");
        }
      }
      write_word(j, format(j, "if (%s) return %s(this as any).%s(%s)%s;", tests,
                           given ? given : "", own->slot, values, given ? ")" : ""));
    }
    Name *inherited = class->base
                          ? find_member(j, seen_kind(j, class, class->base), m->name, 1)
                          : NULL;
    write_word(j, inherited
                      ? format(j, "return (super.%s as any).call(this, ...$a); }", name)
                      : "throw new Error('AbstractMethodError'); }");
  }
}
