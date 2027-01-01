/* Keep source order for repeated annotations. Meta-annotations describe how
 * uses are attached to class objects, including the generated container. */
static void read_annotation(Java *j, Name ***tail) {
  expect(j, "@");
  const char *key = identifier(j);
  while (take(j, ".")) {
    key = identifier(j);
  }
  declare(j, *tail, key, NULL, 0);
  Name *a = **tail;
  *tail = &a->next;
  if (!take(j, "(")) {
    return;
  }
  a->given = source_alloc(j->original->arena, sizeof *a->given);
  *a->given = j->l;
  unsigned depth = 1;
  while (depth) {
    if (j->l.token.kind == TOK_END) {
      error(j, "unterminated annotation");
    }
    if (token_is(&j->l, "(")) {
      depth++;
    }
    if (token_is(&j->l, ")")) {
      depth--;
    }
    if (j->l.token.kind == TOK_NAME) {
      if (!strcmp(key, "Target")) {
        declare(j, &a->members, j->l.token.text, NULL, 0);
      }
      if (strcmp(j->l.token.text, "class")) {
        a->type = j->l.token.text;
      }
    }
    if (j->l.token.kind == TOK_NUMBER) {
      a->type = j->l.token.text;
    }
    next(j);
  }
}

/* What the annotations of CLASS say when it is an annotation type itself. */
static void annotation_traits(Name *class, Name *annotations) {
  Name *retention = lookup(annotations, "Retention");
  Name *repeatable = lookup(annotations, "Repeatable");
  class->is_annotation = 1;
  class->retained = retention && retention->type && !strcmp(retention->type, "RUNTIME");
  class->inherited = lookup(annotations, "Inherited") != NULL;
  class->container = repeatable ? repeatable->type : NULL;
}

/* The default of an element of an annotation type, which starts at GIVEN. */
static void skip_default(Java *j, Name *element) {
  if (element) {
    element->given = source_alloc(j->original->arena, sizeof *element->given);
    *element->given = j->l;
  }
  while (!token_is(&j->l, ";")) {
    if (j->l.token.kind == TOK_END || token_is(&j->l, "}")) {
      error(j, "missing annotation default");
    }
    if (token_is(&j->l, "{")) {
      skip_body(j);
    } else {
      next(j);
    }
  }
}

static void check_class_annotations(Java *j, Name *d) {
  for (Name *a = d->annotations; a; a = a->next) {
    Name *type = lookup(j->declared_types, a->name);
    if (!type || !type->is_annotation) {
      continue;
    }
    Name *target = lookup(type->annotations, "Target");
    if (target && !lookup(target->members, "TYPE") &&
        !lookup(target->members, "TYPE_USE")) {
      error(j, "annotation is not applicable to a type");
    }
    if (lookup(a->next, a->name) && !type->container) {
      error(j, "duplicate non-repeatable annotation");
    }
    Name *value = lookup(type->members, "value");
    if (value && !value->given && !a->given) {
      error(j, "missing annotation element value");
    }
  }
}
