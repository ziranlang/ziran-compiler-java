/* ---- Property names of fields and methods ---- */

/* The name of a field in its object. Java keeps a field apart from a method of the
 * same name and from all fields of the base classes. */
static const char *field_storage(Java *j, Name *class, const Name *field) {
  const char *name = field->name;
  const Name *other = named_member(class->members, name, 1);
  int shared = other && other->is_method;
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
  return shared ? format(j, "%s$%s", name, class->name) : name;
}

static int primitive_kind(const char *kind) {
  return numeric_rank(kind) || !strcmp(kind, "boolean");
}

/* Whether two methods of one name differ in a parameter for certain. */
static int overrides(Java *j, Name *a, Name *b) {
  for (a = a->arguments, b = b->arguments; a && b; a = a->next, b = b->next) {
    size_t n = strcspn(a->type, "<"), m = strcspn(b->type, "<");
    const char *left = piece(j, a->type, n), *right = piece(j, b->type, m);
    if (!strcmp(left, right)) {
      continue;
    }
    int plain = primitive_kind(left) || !strcmp(left, "String"),
        other = primitive_kind(right) || !strcmp(right, "String");
    if (strcmp(left, "Object") && strcmp(right, "Object") &&
        ((plain && other) || (plain && class_of(j, right)) ||
         (other && class_of(j, left)) || (class_of(j, left) && class_of(j, right)))) {
      return 0;
    }
    if (primitive_kind(left) != primitive_kind(right)) {
      return 0;
    }
  }
  return !a && !b;
}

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
    for (; found; found = found->next) {
      if (found->is_static) {
        continue;
      }
      const char *other = member_slot(j, found, 1);
      if (overrides(j, found, own) && !found->is_private) {
        return known->slot = other;
      }
      hides |= !strcmp(other, slot);
    }
  }
  return known->slot = hides ? format(j, "%s$%s", slot, class->name) : slot;
}
