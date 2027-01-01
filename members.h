/* Members that the frontend can type: those of the classes in this source, scanned
 * before any code is written, and those of bound libraries. A library keeps its member
 * types in java.types beside java.bindings, as tests/coverage/libgdx/TypeTable.java
 * writes them. Types are spelled as everywhere in this frontend: a class by its simple
 * name, and one that the source does not import by a generated alias. */

enum { LAMBDA_NONE = -1, LAMBDA_REFERENCE = 100, ARGUMENT_LIMIT = 64 };

static const char *piece(Java *j, const char *text, size_t length) {
  return source_text(j->l.source->arena, text, length);
}

/* A name that stays when a block ends, unlike the local classes before it. */
static Name *declare_last(Java *j, Name **names, const char *name, const char *type) {
  while (*names) {
    Name *last = (*names)->index && (*names)->index->first == *names
                     ? (*names)->index->last
                     : *names;
    names = &last->next;
  }
  declare(j, names, name, type, 0);
  return *names;
}

/* ---- Library tables ---- */

/* Read <K,V:Bound> after its opening angle. Returns the text after the closing one. */
static const char *type_variables(Java *j, const char *text, Name **variables) {
  unsigned depth = 0;
  const char *start = text;
  for (;; text++) {
    if (*text == '<') {
      depth++;
    } else if (*text == '>' && depth) {
      depth--;
    } else if (!depth && (*text == ',' || *text == '>')) {
      size_t name = strcspn(start, ":,>");
      declare(j, variables, piece(j, start, name),
              start[name] == ':' ? piece(j, start + name + 1, text - start - name - 1)
                                 : NULL,
              0);
      start = text + 1;
      if (*text == '>') {
        return start;
      }
    }
  }
}

static void library_rows(Java *j, const char *text, const char *directory) {
  const char *row = strchr(text, '\n') + 1;
  const char *prefix = piece(j, row, strcspn(row, "\n"));
  for (row = strstr(row, "\n@"); row; row = strstr(row, "\n@")) {
    row += 2;
    size_t flags = strcspn(row, " ");
    const char *name = row + flags + 1;
    size_t length = strcspn(name, "<|");
    /* "~" stands for the package of the library. Its tables can also give classes of
     * the JDK that the library makes itself. */
    int own = *name == '~';
    const char *full = piece(j, name + own, length - own);
    declare(j, &j->libraries->classes, own ? format(j, "%s%s", prefix, full) : full,
            NULL, 0);
    Name *class = j->libraries->classes;
    class->prefix = own ? prefix : piece(j, full, strrchr(full, '.') + 1 - full);
    class->is_interface = *row == 'i';
    class->is_enum = *row == 'e';
    class->calls_replaceable = memchr(row, 'l', flags) != NULL;
    class->container = directory;
    const char *nested = strrchr(full, '.');
    if (own && nested && *row == 'c' && !memchr(row, 's', flags)) {
      const char *around = nested;
      while (around > full && around[-1] != '.') {
        around--;
      }
      if (*around >= 'A' && *around <= 'Z') {
        class->encloser =
            format(j, "%s%s", prefix, piece(j, full, (size_t)(nested - full)));
      }
    }
    const char *part = name + length;
    if (*part == '<') {
      part = type_variables(j, part + 1, &class->parameters);
    }
    for (int i = 0; *part == '|'; i++) {
      size_t spelled = strcspn(++part, "|\n");
      if (i) {
        declare(j, &class->interfaces, piece(j, part, spelled), NULL, 0);
      } else if (spelled) {
        class->base = piece(j, part, spelled);
      }
      part += spelled;
    }
    class->rows = part + 1;
    row = part;
  }
}

/* Entries of the classes, members that the entry spells differently, and members that
 * only work when another file of the library runs as well. */
static void library_entries(Java *j, const char *text, const char *directory) {
  while (*text) {
    size_t length = strcspn(text, "\n"), name = strcspn(text, " #\n");
    Name *class = lookup(j->libraries->classes, piece(j, text, name));
    const char *rest = text + name;
    const char *entry = memchr(rest, ' ', length - name);
    if (class && entry) {
      const char *target = piece(j, entry + 1, text + length - entry - 1);
      if (*rest != '#') {
        class->type = format(j, "%s%s", directory, target);
      } else if (!strchr(target, ':')) {
        declare(j, &class->needs, piece(j, rest + 1, entry - rest - 1),
                format(j, "%s%s", directory, target), 0);
      } else {
        size_t spelled = strcspn(rest + 1, "( ");
        const char *open = rest + 1 + spelled;
        declare(j, &class->slots, piece(j, rest + 1, spelled), strchr(target, ':') + 1,
                0);
        class->slots->overload = piece(j, target, strcspn(target, ":"));
        class->slots->signature =
            *open == '(' ? piece(j, open + 1, strcspn(open + 1, ")")) : NULL;
      }
    }
    text += length + (text[length] == '\n');
  }
}

static int readable(const char *path) {
  HostFileInfo status;
  return !host_stat(path, 1, &status) && status.kind == HOST_FILE;
}

/* The table of a module directory, which ends in a slash. */
static void load_library(Java *j, const char *directory) {
  const char *types = format(j, "%sjava.types", directory);
  if (lookup(j->libraries->files, types)) {
    return;
  }
  declare(j, &j->libraries->files, types, NULL, 0);
  if (!readable(types)) {
    return;
  }
  size_t length;
  const char *text = frontend_read_source(j->frontend, types, &length);
  library_rows(j, text, directory);
  text = frontend_read_source(j->frontend, format(j, "%sjava.bindings", directory),
                              &length);
  library_entries(j, text, directory);
}

/* A library class by its full name. Only a table for its package is read, and for a
 * class of the JDK the tables of the libraries that this source names. */
static Name *library_class(Java *j, const char *name) {
  int jdk = !strncmp(name, "java.", 5);
  if (!j->libraries->scanned && strncmp(name, "javax.", 6) &&
      strncmp(name, "android.", 8)) {
    j->libraries->scanned = 1;
    const char *root = format(j, "%s/modules", j->frontend->compiler_root);
    char **names = NULL;
    int count = host_list(root, &names);
    for (int i = 0; i < count; i++) {
      const char *directory = format(j, "%s/%s/", root, names[i]);
      const char *types = format(j, "%sjava.types", directory);
      FILE *file = names[i][0] == '.' ? NULL : host_fopen(types, "rb");
      free(names[i]);
      if (!file) {
        continue;
      }
      char title[256], prefix[256];
      if (fgets(title, sizeof title, file) && fgets(prefix, sizeof prefix, file)) {
        declare(j, &j->libraries->packages, piece(j, prefix, strcspn(prefix, "\n")),
                directory, 0);
      }
      fclose(file);
    }
    free(names);
  }
  for (Name *p = j->libraries->packages; p; p = p->next) {
    if (jdk ? strstr(j->original->text, p->name) != NULL ||
                  (!strncmp(name, "java.nio.", 9) && program_binds(j))
            : !strncmp(name, p->name, strlen(p->name))) {
      load_library(j, p->type);
    }
  }
  return lookup(j->libraries->classes, name);
}

/* ---- Spelling ---- */

static Name *spelling(Java *j, Name *class, const char *simple) {
  for (Name *s = j->spelled->classes; s; s = s->next) {
    if (s->library == class) {
      return s;
    }
  }
  declare(j, &j->spelled->classes, class->name, simple, 0);
  j->spelled->classes->library = class;
  return j->spelled->classes;
}

static int own_module(Java *j, const Name *class) {
  return class->home && (!strcmp(class->container, j->original->path) ||
                         same_group(j, class->container));
}

/* What this source calls a class, which is an alias if no import names it. */
static const char *library_name(Java *j, Name *class) {
  if (own_module(j, class)) {
    return class->name;
  }
  Name *spelled = spelling(j, class, NULL);
  if (!spelled->type && class->home && class_of(j, class->name) == class) {
    spelled->type = imported_type(j, class->name);
  }
  if (!spelled->type) {
    const char *nested = class->name + (class->prefix ? strlen(class->prefix) : 0);
    while (*nested >= 'a' && *nested <= 'z' && strchr(nested, '.')) {
      nested = strchr(nested, '.') + 1;
    }
    char *alias = (char *)format(j, "$$%s", nested);
    for (char *p = alias; *p; p++) {
      if (*p == '.') {
        *p = '$';
      }
    }
    spelled->type = lookup(j->declared_types, alias)
                        ? format(j, "%s$%u", alias, ++j->serial)
                        : alias;
    declare_last(j, &j->declared_types, spelled->type, class->name)->library = class;
  }
  return spelled->type;
}

/* The class of a name in the generated source. Importing an unbound class is
 * legal, since a program may only name it. Constructing one is not. */
static const char *library_value(Java *j, Name *class) {
  if (class->prefix && !class->type) {
    /* A nested class without an export of its own is a member of its class. */
    const char *simple = strrchr(class->name, '.');
    Name *outer = simple ? lookup(j->libraries->classes,
                                  piece(j, class->name, (size_t)(simple - class->name)))
                         : NULL;
    if (outer && outer->type) {
      return format(j, "%s%s", library_value(j, outer), simple);
    }
    error(j, format(j, "%s has no binding", class->name));
  }
  const char *name = library_name(j, class);
  spelling(j, class, name)->used |= 2;
  return class->home ? name : imported_type(j, name);
}

/* A type may come from a method of another file, which this source does not name. */
static void name_in_type(Java *j, Name *class) {
  if (!own_module(j, class)) {
    library_name(j, class);
    spelling(j, class, NULL)->used |= 1;
  }
}

static const char *kind_argument(Java *j, const char *kind, int index);

static const char *join(Java *j, const char *text, const char *more, size_t length) {
  return format(j, "%s%.*s", text, (int)length, more);
}

static Name *source_class(Java *j, const char *name);
static Name *jdk_class(Java *j, const char *name);

/* A type of the table as a kind of this frontend. */
static const char *library_kind(Java *j, Name *class, const char *text) {
  const char *out = "";
  while (*text) {
    size_t n = strcspn(text, "<>,[]");
    if (!n) {
      out = join(j, out, text++, 1);
      continue;
    }
    const char *word = piece(j, text, n);
    if (!strcmp(word, ".")) {
      out = format(j, "%s%s", out, library_name(j, class));
      const char *parameters = "";
      for (Name *p = class->parameters; p; p = p->next) {
        parameters = format(j, "%s%s%s", p->name, *parameters ? "," : "", parameters);
      }
      if (*parameters) {
        out = format(j, "%s<%s>", out, parameters);
      }
    } else if (*word == '~') {
      Name *other =
          lookup(j->libraries->classes, format(j, "%s%s", class->prefix, word + 1));
      out = format(j, "%s%s", out, other ? library_name(j, other) : "Object");
    } else if (!strncmp(word, "java.lang.", 10) && strcmp(word, "java.lang.Runnable") &&
               (strcmp(word, "java.lang.Iterable") || source_class(j, "Iterable"))) {
      out = format(j, "%s%s", out, word + 10);
    } else {
      Name *made = lookup(j->libraries->classes, word);
      made = made ? made : jdk_class(j, word);
      out = format(j, "%s%s", out, made ? library_name(j, made) : word);
    }
    text += n;
  }
  return out;
}

/* A type in the source of CLASS as a kind of this source. */
static const char *source_kind(Java *j, Name *class, const char *text) {
  const char *out = "";
  while (*text) {
    size_t n = strcspn(text, "<>,[]");
    if (!n) {
      out = join(j, out, text++, 1);
      continue;
    }
    const char *word = piece(j, text, n);
    Name *named = lookup(class->parameters, word) ? NULL : class_of(class->home, word);
    if (named && !named->prefix && !named->home) {
      named = lookup(class->home->units, named->name);
    }
    out =
        format(j, "%s%s", out,
               named && (named->prefix || named->home) ? library_name(j, named) : word);
    text += n;
  }
  return out;
}

/* A type that CLASS names, as a kind of this source. */
static const char *seen_kind(Java *j, Name *class, const char *text) {
  return class->prefix ? library_kind(j, class, text)
         : class->home ? source_kind(j, class, text)
                       : text;
}

/* ---- Classes and their type arguments ---- */

static Name *class_of(Java *j, const char *kind) {
  if (!kind || !*kind || kind[strlen(kind) - 1] == ']') {
    return NULL;
  }
  size_t n = strcspn(kind, "<");
  const char *base = kind[n] ? piece(j, kind, n) : kind;
  Name *declared = reified_declaration(j, base);
  if (declared && (declared->library || declared->members)) {
    return declared->library ? declared->library : declared;
  }
  Name *unit = lookup(j->units, base);
  unit = unit ? unit : source_class(j, unaliased(j, base));
  return unit ? unit : declared;
}

/* Storage of a library type in the generated source. The library keeps a class without
 * an entry to itself, so such a value has no more precise type there. */
static const char *typed_arguments(Java *j, const char *out, const char *kind) {
  const char *actual;
  for (int i = 0; (actual = kind_argument(j, kind, i)); i++) {
    size_t n = strcspn(actual, "[");
    if (strchr(actual, '<')) {
      n = actual[strlen(actual) - 1] == ']'
              ? (size_t)(strrchr(actual, '>') + 1 - actual)
              : strlen(actual);
    }
    const char *element = piece(j, actual, n);
    out = format(j, "%s%s%s%s", out, i ? "," : "<",
                 !strcmp(element, "Object") ? "any" : mapped_type(j, element),
                 actual + n);
  }
  return strchr(out, '<') ? format(j, "%s>", out) : out;
}

/* A raw type takes anything in the place of its parameters. */
static const char *raw_arguments(Java *j, const Name *class, const char *out) {
  const char *any = "";
  for (const Name *p = class->parameters; p; p = p->next) {
    any = format(j, "%s%sany", any, *any ? "," : "");
  }
  return *any ? format(j, "%s<%s>", out, any) : out;
}

static const char *library_storage(Java *j, Name *class, const char *kind) {
  if (!class->type && !class->home) {
    return "any";
  }
  const char *out = library_name(j, class);
  spelling(j, class, out)->used |= 1;
  out = class->home ? out : imported_type(j, out);
  return strchr(kind, '<') ? typed_arguments(j, out, kind)
                           : raw_arguments(j, class, out);
}

static const char *kind_argument(Java *j, const char *kind, int index) {
  const char *p = strchr(kind, '<');
  if (!p) {
    return NULL;
  }
  unsigned depth = 0;
  const char *start = ++p;
  for (; *p; p++) {
    if (*p == '<') {
      depth++;
    } else if (*p == '>' && depth) {
      depth--;
    } else if (!depth && (*p == ',' || *p == '>')) {
      if (!index--) {
        /* A generic class of the source has normalized arguments. */
        const char *actual = piece(j, start, p - start);
        return java_argument(j, actual);
      }
      start = p + 1;
    }
  }
  return NULL;
}

/* Declarations are added at the front, so the last parameter comes first. */
static int parameter_index(Name *parameter) {
  int index = 0;
  while ((parameter = parameter->next)) {
    index++;
  }
  return index;
}

/* TEXT with the type variables of CLASS replaced by the arguments of KIND. */
static const char *with_arguments(Java *j, Name *class, const char *kind,
                                  const char *text) {
  if (!class->parameters || !text) {
    return text;
  }
  const char *out = "";
  while (*text) {
    size_t n = strcspn(text, "<>,[]");
    if (!n) {
      out = join(j, out, text++, 1);
      continue;
    }
    Name *variable = lookup(class->parameters, piece(j, text, n));
    if (variable) {
      const char *actual = kind_argument(j, kind, parameter_index(variable));
      if (!actual) {
        actual = variable->type ? variable->type : "Object";
        actual = seen_kind(j, class, actual);
      }
      out = format(j, "%s%s", out, actual);
    } else {
      out = join(j, out, text, n);
    }
    text += n;
  }
  return out;
}

/* KIND, whose class is CLASS, as the class or interface WANTED that it extends. */
static const char *supertype(Java *j, Name *class, const char *kind, const Name *wanted,
                             unsigned depth) {
  if (!class || class == wanted || depth > 60) {
    return class ? kind : NULL;
  }
  const char *found = NULL;
  if (class->base) {
    const char *base = with_arguments(j, class, kind, seen_kind(j, class, class->base));
    found = supertype(j, class_of(j, base), base, wanted, depth + 1);
  }
  for (Name *i = class->interfaces; i && !found; i = i->next) {
    const char *base = with_arguments(j, class, kind, seen_kind(j, class, i->name));
    found = supertype(j, class_of(j, base), base, wanted, depth + 1);
  }
  return found;
}

/* The arguments that new NAME<>() gets from the type EXPECTED around it. */
static const char *diamond(Java *j, const char *name, const char *expected) {
  Name *class = class_of(j, name);
  size_t n = strlen(name);
  if (!strncmp(expected, name, n) && expected[n] == '<') {
    return expected;
  }
  if (!class || class->prefix || !class->parameters) {
    return name;
  }
  const char *own = "";
  for (Name *p = class->parameters; p; p = p->next) {
    own = format(j, "%s%s%s", p->name, *own ? "," : "", own);
  }
  const char *seen =
      supertype(j, class, format(j, "%s<%s>", name, own), class_of(j, expected), 0);
  const char *out = "";
  for (Name *p = class->parameters; p; p = p->next) {
    const char *actual = NULL, *variable;
    for (int i = 0; seen && !actual && (variable = kind_argument(j, seen, i)); i++) {
      actual = strcmp(variable, p->name) ? NULL : kind_argument(j, expected, i);
    }
    out = format(j, "%s%s%s", actual ? actual : "Object", *out ? "," : "", out);
  }
  return format(j, "%s<%s>", name, out);
}

/* ---- Members ---- */

static void library_method(Java *j, Name *class, const char *row) {
  const char *open = strchr(row, '('), *p = open + 1;
  declare(j, &class->members, piece(j, row, open - row), NULL, 0);
  Name *method = class->members, **tail = &method->arguments;
  method->is_method = 1;
  while (*p != ')') {
    unsigned depth = 0;
    const char *start = p;
    while (depth || (*p != ',' && *p != ')')) {
      depth += *p == '<';
      depth -= *p == '>';
      p++;
    }
    size_t length = p - start;
    if (length > 3 && !strncmp(p - 3, "...", 3)) {
      method->variadic = 1;
      declare(j, tail, "", format(j, "%.*s[]", (int)length - 3, start), 0);
    } else {
      declare(j, tail, "", piece(j, start, length), 0);
    }
    tail = &(*tail)->next;
    method->arity++;
    p += *p == ',';
  }
  p += 2;
  for (; *p != ' ' && *p != '<'; p++) {
    method->is_static |= *p == 's';
    method->is_abstract |= *p == 'a';
  }
  if (*p == '<') {
    p = type_variables(j, p + 1, &method->parameters);
  }
  p++;
  method->type = piece(j, p, strcspn(p, "\n"));
}

static Name *members_of(Java *j, Name *class) {
  const char *row = class->rows;
  class->rows = NULL;
  for (; row && *row && *row != '@'; row += strcspn(row, "\n") + 1) {
    if (*row == '-') {
      class->hidden = piece(j, row + 1, strcspn(row, "\n") - 1);
      continue;
    }
    if (*row != '=') {
      library_method(j, class, row);
      continue;
    }
    const char *kind = strchr(row, ' ') + 1, *p = kind + strcspn(kind, " ");
    const char *shared = piece(j, kind, p - kind);
    while (*p == ' ') {
      size_t length = strcspn(++p, " \n");
      declare(j, &class->members, piece(j, p, length), shared, row[1] == 's');
      p += length;
    }
  }
  return class->members;
}

/* The table of the JDK tells only the number of parameters for some overloads. */
static int counted(const Name *method) {
  return method->by_arity && method->arity && !method->arguments;
}

static int same_parameters(Name *a, Name *b) {
  if (counted(a) || counted(b)) {
    return a->arity == b->arity;
  }
  const Name *p = a->arguments, *q = b->arguments;
  for (; p && q; p = p->next, q = q->next) {
    const Name *left = lookup(a->parameters, p->type),
               *right = lookup(b->parameters, q->type);
    const char *bound = left && left->type ? left->type : "Object",
               *other = right && right->type ? right->type : "Object";
    if (strcmp(p->type, q->type) || strcmp(bound, other)) {
      return 0;
    }
  }
  return !p && !q;
}

/* A type that MEMBER of CLASS names, as seen through KIND. */
static const char *viewed_kind(Java *j, Name *class, const char *kind,
                               const Name *member, const char *type) {
  /* A static method can only name type variables of its own. */
  type = seen_kind(j, class, type);
  return member->is_static && strcmp(member->name, "new")
             ? type
             : with_arguments(j, class, kind, type);
}

/* A member as seen through KIND, with the type arguments in place. */
static Name *member_view(Java *j, Name *class, const char *kind, Name *member) {
  Name *view = source_alloc(j->l.source->arena, sizeof *view);
  *view = *member;
  view->next = NULL;
  view->index = NULL;
  view->declaring = class;
  view->original = member;
  view->arguments = NULL;
  const char *type = member->type ? member->type : "void";
  view->type = viewed_kind(j, class, kind, member, type);
  Name **tail = &view->arguments;
  for (Name *p = member->arguments; p; p = p->next) {
    declare(j, tail, p->name, viewed_kind(j, class, kind, member, p->type), 0);
    tail = &(*tail)->next;
  }
  return view;
}

/* Whether the declared type of MEMBER is a type parameter, so that only the arguments
 * of its class or of the call tell the type of a use. */
static int returns_variable(const Name *member) {
  const Name *declared = member->original ? member->original : member;
  return declared->type && (lookup(member->declaring->parameters, declared->type) ||
                            lookup(declared->parameters, declared->type));
}

/* Members of a name (or the abstract methods, without one), nearest class first. */
static void collect_members(Java *j, const char *kind, const char *name, int call,
                            Name **found, unsigned depth) {
  Name *class = class_of(j, kind);
  if (!class || depth > 60) {
    return;
  }
  Name *members = members_of(j, class);
  for (Name *m = name ? lookup(members, name) : members; m;
       m = name ? lookup(m->next, name) : m->next) {
    if (m->is_method != call) {
      continue;
    }
    Name *view = member_view(j, class, kind, m), **tail = found;
    while (*tail &&
           !(!strcmp((*tail)->name, view->name) && same_parameters(*tail, view))) {
      tail = &(*tail)->next;
    }
    if (!*tail) {
      *tail = view;
    }
  }
  if (name && !strcmp(name, "new")) {
    return;
  }
  if (class->base) {
    const char *base = seen_kind(j, class, class->base);
    collect_members(j, with_arguments(j, class, kind, base), name, call, found,
                    depth + 1);
  }
  for (Name *i = class->interfaces; i; i = i->next) {
    const char *parent = seen_kind(j, class, i->name);
    collect_members(j, with_arguments(j, class, kind, parent), name, call, found,
                    depth + 1);
  }
}

static Name *find_member(Java *j, const char *kind, const char *name, int call) {
  Name *found = NULL;
  collect_members(j, kind, name, call, &found, 0);
  return found;
}

static int subclass_of(Java *j, const char *kind, const Name *wanted, unsigned depth) {
  Name *class = class_of(j, kind);
  if (!class || depth > 60) {
    return 0;
  }
  if (class == wanted || !strcmp(class->name, wanted->name)) {
    return 1;
  }
  const char *base = class->base;
  if (base && subclass_of(j, seen_kind(j, class, base), wanted, depth + 1)) {
    return 1;
  }
  for (Name *i = class->interfaces; i; i = i->next) {
    if (subclass_of(j, seen_kind(j, class, i->name), wanted, depth + 1)) {
      return 1;
    }
  }
  return 0;
}

/* The single abstract method of an interface, as seen through KIND. */
static Name *interface_method(Java *j, const char *kind) {
  Name *class = class_of(j, kind);
  if (!class || !class->is_interface) {
    return NULL;
  }
  Name *methods = NULL, *only = NULL;
  collect_members(j, kind, NULL, 1, &methods, 0);
  for (Name *m = methods; m; m = m->next) {
    if (m->is_static || m->is_default || (m->declaring->prefix && !m->is_abstract) ||
        !strcmp(m->name, "toString") || !strcmp(m->name, "hashCode") ||
        !strcmp(m->name, "equals")) {
      continue;
    }
    if (only) {
      return NULL;
    }
    only = m;
  }
  if (only) {
    only->parameter = only->arguments ? only->arguments->type : NULL;
    only->thrown = NULL;
  }
  return only;
}

/* ---- Calls ---- */

static int numeric_rank(const char *kind) {
  static const char *const order[] = {"byte", "short", "char",  "int",
                                      "long", "float", "double"};
  for (int i = 0; i < 7; i++) {
    if (!strcmp(kind, order[i])) {
      return i + 1;
    }
  }
  return 0;
}

static int boxed_kind(const char *kind) {
  static const char *const names[] = {"Integer", "Float",     "Double",
                                      "Long",    "Boolean",   "Byte",
                                      "Short",   "Character", "Object"};
  for (size_t i = 0; i < sizeof names / sizeof *names; i++) {
    if (!strcmp(kind, names[i])) {
      return 1;
    }
  }
  return 0;
}

/* How well an argument fits, for a choice between overloads. Zero rules it out. */
static int accepts(Java *j, Name *method, const char *parameter, const char *kind) {
  const char *object = box_object(j, kind);
  kind = object ? object : kind;
  if (!*kind) {
    return 1;
  }
  if (!strcmp(parameter, kind)) {
    return 20;
  }
  int to = numeric_rank(parameter), from = numeric_rank(kind);
  if (to && from) {
    return to > from && strcmp(parameter, "char") ? 18 - (to - from) : 0;
  }
  Name *variable = lookup(method->parameters, parameter);
  if (variable && variable->type) {
    /* The nearer bound of two type parameters fits better. */
    Name *bound = class_of(j, variable->type), *given = class_of(j, kind);
    if (bound && given) {
      return subclass_of(j, kind, bound, 0) ? 3 : 0;
    }
    if (bound && strncmp(variable->type, "Comparable", 10) &&
        (from || !strcmp(kind, "String") || kind[strlen(kind) - 1] == ']')) {
      return 0;
    }
  }
  if (variable || !strcmp(parameter, "Object")) {
    return 2;
  }
  if (to || !strcmp(parameter, "boolean")) {
    return boxed_kind(kind);
  }
  if (from || !strcmp(kind, "boolean")) {
    return !strcmp(parameter, "Integer") || !strcmp(parameter, "Number");
  }
  int array = parameter[strlen(parameter) - 1] == ']';
  if (array != (kind[strlen(kind) - 1] == ']')) {
    return 0;
  }
  if (array) {
    size_t element = strcspn(parameter, "["), other = strcspn(kind, "[");
    return element == other && !strncmp(parameter, kind, element) ? 19
           : numeric_rank(piece(j, parameter, element)) ||
                   numeric_rank(piece(j, kind, other))
               ? 0
               : 2;
  }
  if (!strcmp(kind, "String") || builder_type(j, kind)) {
    return !strcmp(parameter, "CharSequence") ? 10 : 0;
  }
  Name *wanted = class_of(j, parameter), *given = class_of(j, kind);
  if (!wanted || !given) {
    size_t base = strcspn(parameter, "<");
    if (base == strcspn(kind, "<") && !strncmp(parameter, kind, base)) {
      return 19;
    }
    return strcmp(parameter, "String") != 0;
  }
  return given == wanted ? 19 : subclass_of(j, kind, wanted, 0) ? 10 : 0;
}

static int names_count(const Name *names) {
  int count = 0;
  for (; names; names = names->next) {
    count++;
  }
  return count;
}

static const char *parameter_kind(Java *j, Name *method, int index, int count) {
  Name *p = method->arguments;
  for (int i = 0; p && p->next && i < index; i++) {
    p = p->next;
  }
  int arity = names_count(method->arguments);
  if (!p || !method->variadic || index < arity - 1 ||
      (count == arity && index == arity - 1 && method->spread)) {
    return p ? p->type : "";
  }
  return piece(j, p->type, strlen(p->type) - 2);
}

static int fits(Name *method, int count) {
  return method->variadic ? count >= names_count(method->arguments) - 1
                          : count == method->arity;
}

/* From an opening parenthesis: the arguments and whether one is a lambda. */
static int count_arguments(Java *j, int *lambda) {
  Lexer look = j->l;
  int count = 0, depth = 0;
  *lambda = 0;
  do {
    Token token = look.token;
    if (token.kind == TOK_END) {
      break;
    }
    if (depth == 1 && !count && !token_is(&look, ")")) {
      count = 1;
    }
    if (token_is(&look, "(") || token_is(&look, "[") || token_is(&look, "{")) {
      depth++;
    } else if (token_is(&look, ")") || token_is(&look, "]") || token_is(&look, "}")) {
      depth--;
    } else if (depth == 1 && token_is(&look, ",")) {
      count++;
    } else if (depth == 1 && token_is(&look, "->")) {
      *lambda = 1;
    }
    lex_next(&look);
    if (depth == 1 && token.kind == TOK_OPERATOR && !strcmp(token.text, ":") &&
        token_is(&look, ":")) {
      *lambda = 1;
    }
    if (token.kind == TOK_NAME && *token.text >= 'A' && *token.text <= 'Z' &&
        token_is(&look, "<")) {
      Lexer type = look;
      if (skip_type_arguments(&type, 0)) {
        look = type;
      }
    }
  } while (depth);
  return count;
}

/* The same for a call whose name comes first. */
static int next_arguments(Java *j, int *lambda) {
  Java call = *j;
  lex_next(&call.l);
  return count_arguments(&call, lambda);
}

static int reference_path(Java *j, Lexer *end);

/* Whether the argument that starts here ends in ::name. */
static int value_reference_ahead(Java *j) {
  int depth = 0;
  for (Lexer look = j->l; look.token.kind != TOK_END; lex_next(&look)) {
    if (token_is(&look, "(") || token_is(&look, "[") || token_is(&look, "{")) {
      depth++;
    } else if (token_is(&look, ")") || token_is(&look, "]") || token_is(&look, "}")) {
      if (!depth--) {
        return 0;
      }
    } else if (!depth && (token_is(&look, ",") || token_is(&look, ";"))) {
      return 0;
    } else if (!depth && token_is(&look, ":")) {
      lex_next(&look);
      return token_is(&look, ":");
    }
  }
  return 0;
}

/* The parameters of a lambda that starts here. */
static int lambda_parameters(Java *j) {
  Lexer look = j->l;
  if (reference_path(j, &look)) {
    return LAMBDA_REFERENCE;
  }
  look = j->l;
  if (look.token.kind == TOK_NAME) {
    lex_next(&look);
    if (token_is(&look, "->")) {
      return 1;
    }
    return token_is(&j->l, "new") && value_reference_ahead(j) ? LAMBDA_REFERENCE
                                                              : LAMBDA_NONE;
  }
  if (!token_is(&look, "(")) {
    return look.token.kind == TOK_STRING && value_reference_ahead(j) ? LAMBDA_REFERENCE
                                                                     : LAMBDA_NONE;
  }
  int ignored, count = count_arguments(j, &ignored), depth = 0;
  do {
    depth += token_is(&look, "(");
    depth -= token_is(&look, ")");
    lex_next(&look);
  } while (depth && look.token.kind != TOK_END);
  return token_is(&look, "->")      ? count
         : value_reference_ahead(j) ? LAMBDA_REFERENCE
                                    : LAMBDA_NONE;
}

/* Replace the type variables of a generic method by what its arguments show. */
/* What FORMAL calls VARIABLE in the type ACTUAL of an argument. */
static const char *argument_of(Java *j, const char *formal, const char *actual,
                               const char *variable) {
  const char *object = box_object(j, actual);
  size_t n = strlen(formal), m = strlen(actual);
  if (!strcmp(formal, variable)) {
    return !*actual || !strcmp(actual, "null") ? NULL : object ? object : boxed(actual);
  }
  if (n > 2 && m > 2 && formal[n - 1] == ']' && actual[m - 1] == ']') {
    const char *element = piece(j, actual, m - 2);
    return plain_kind(element)
               ? NULL
               : argument_of(j, piece(j, formal, n - 2), element, variable);
  }
  const char *part, *given, *found = NULL;
  if (strchr(formal, '<')) {
    const char *seen =
        supertype(j, class_of(j, actual), actual, class_of(j, formal), 0);
    actual = seen ? seen : actual;
  }
  for (int i = 0; !found && (part = kind_argument(j, formal, i)) &&
                  (given = kind_argument(j, actual, i));
       i++) {
    found = argument_of(j, part, given, variable);
  }
  return found;
}

/* What the lambda for FORMAL shows about VARIABLE: GIVEN are the types of its
 * parameters as far as they are written, and j->written is the kind of its value. */
static const char *lambda_argument(Java *j, const char *formal, const char **given,
                                   const char *variable) {
  Name *method = functional_method(j, formal);
  const char *found = NULL;
  int i = 0;
  for (Name *p = method ? method->arguments : NULL; p && i < 2 && !found; p = p->next) {
    const char *kind = given[i++];
    found = kind && p->type ? argument_of(j, p->type, kind, variable) : NULL;
  }
  return found || !method || !j->written || !*j->written || !method->type
             ? found
             : argument_of(j, method->type, j->written, variable);
}

/* Whether METHOD is Map.of in library/, which takes its pairs as plain objects. */
static int takes_pairs(Java *j, const Name *method) {
  return method->variadic && !strcmp(method->name, "of") &&
         names_count(method->parameters) == 2 && method->declaring &&
         shipped_kind(j, method->declaring->name);
}

/* What every second of these KINDS from INDEX on has in common. */
static const char *pair_argument(Java *j, const char **kinds, int count, int index) {
  const char *common = NULL;
  for (int i = index; i < count; i += 2) {
    const char *object = box_object(j, kinds[i]);
    const char *kind = object ? object : boxed(kinds[i]);
    if (!*kind || !strcmp(kind, "null")) {
      return NULL;
    }
    if (common && strcmp(common, kind)) {
      return holds_number(j, kind) ? "Object" : NULL;
    }
    common = kind;
  }
  return common;
}

static int counts_as_number(const char *kind) {
  return numeric_rank(kind) ? strcmp(kind, "char") != 0
                            : !strcmp(kind, "Integer") || !strcmp(kind, "Double") ||
                                  !strcmp(kind, "Float") || !strcmp(kind, "Long") ||
                                  !strcmp(kind, "Short") || !strcmp(kind, "Byte") ||
                                  !strcmp(kind, "Number");
}

/* The nearest class that KIND extends, or else an interface that it has, which OTHER
 * has as well. */
static const char *shared_base(Java *j, const char *kind, const char *other,
                               int interfaces, unsigned depth) {
  Name *class = class_of(j, kind);
  if (!class || depth > 60) {
    return NULL;
  }
  if (!class->is_interface == !interfaces && subclass_of(j, other, class, 0)) {
    return kind;
  }
  const char *found = NULL;
  for (Name *i = interfaces ? class->interfaces : NULL; i && !found; i = i->next) {
    found = shared_base(j, with_arguments(j, class, kind, seen_kind(j, class, i->name)),
                        other, interfaces, depth + 1);
  }
  return found || !class->base
             ? found
             : shared_base(
                   j, with_arguments(j, class, kind, seen_kind(j, class, class->base)),
                   other, interfaces, depth + 1);
}

/* What values of two kinds have in common. */
static const char *shared_kind(Java *j, const char *a, const char *b) {
  if (!*a || !strcmp(a, "null") || !strcmp(boxed(a), boxed(b))) {
    return b;
  }
  if (!*b || !strcmp(b, "null")) {
    return a;
  }
  if (counts_as_number(a) && counts_as_number(b)) {
    return "Number";
  }
  const char *found = shared_base(j, a, b, 0, 0);
  found = found ? found : shared_base(j, a, b, 1, 0);
  return found ? found : "Object";
}

/* Whether the values for one type parameter of METHOD have different kinds, which the
 * generated source has to say. */
static int mixes_kinds(Java *j, Name *method, const char **kinds, int count) {
  for (Name *v = method->declaring->prefix ? NULL : method->parameters; v;
       v = v->next) {
    const char *first = NULL;
    for (int i = 0; i < count; i++) {
      const char *formal = parameter_kind(j, method, i, count);
      const char *given = *formal ? argument_of(j, formal, kinds[i], v->name) : NULL;
      if (!given || !*given || !strcmp(given, "null")) {
        continue;
      }
      if (first && strcmp(boxed(first), boxed(given))) {
        return 1;
      }
      first = given;
    }
  }
  return 0;
}

/* The type arguments of a call that passes values of these KINDS. With GIVEN a lambda
 * comes after them, and the call is where a value of j->expected belongs. */
static const char *lambda_arguments(Java *j, Name *method, const char **kinds,
                                    int count, const char *formal, const char **given) {
  const char *arguments = "";
  for (Name *v = method->parameters; v; v = v->next) {
    const char *actual = NULL;
    for (int i = 0; i < count; i++) {
      const char *formal = parameter_kind(j, method, i, count);
      const char *given = *formal ? argument_of(j, formal, kinds[i], v->name) : NULL;
      actual = given && actual ? shared_kind(j, actual, given) : given ? given : actual;
    }
    if (!actual && takes_pairs(j, method)) {
      actual = pair_argument(j, kinds, count, v != method->parameters);
    }
    if (given && !actual) {
      actual = lambda_argument(j, formal, given, v->name);
    }
    if (given && !actual && j->expected && method->type) {
      actual = argument_of(j, method->type, j->expected, v->name);
    }
    if (!actual) {
      actual = v->type ? seen_kind(j, method->declaring, v->type) : "Object";
    }
    arguments = format(j, "%s%s%s", actual, *arguments ? "," : "", arguments);
  }
  return format(j, "<%s>", arguments);
}

static const char *inferred_arguments(Java *j, Name *method, const char **kinds,
                                      int count) {
  return lambda_arguments(j, method, kinds, count, NULL, NULL);
}

/* The type ARGUMENTS of METHOD, which follow parameter_index, as its source has them.
 */
static const char *declared_order(Java *j, const Name *method, const char *arguments) {
  const char *out = "";
  for (Name *v = method->parameters; v; v = v->next) {
    out = format(j, "%s%s%s", out, *out ? "," : "",
                 kind_argument(j, arguments, parameter_index(v)));
  }
  return format(j, "<%s>", out);
}

/* The type FORMAL of a lambda after the values of these KINDS. */
static const char *lambda_kind(Java *j, Name *method, const char **kinds, int count,
                               const char *formal, const char **given) {
  Name variables = {.parameters = method->parameters};
  return !variables.parameters
             ? formal
             : with_arguments(j, &variables,
                              lambda_arguments(j, method, kinds, count, formal, given),
                              formal);
}

static const char *inferred(Java *j, Name *method, const char **kinds, int count,
                            const char *text) {
  Name variables = {.parameters = method->parameters};
  return !variables.parameters
             ? text
             : with_arguments(j, &variables,
                              inferred_arguments(j, method, kinds, count), text);
}

/* A class object has one type in the generated source, so a method with a parameter
 * Class<T> needs its type arguments in the call. */
static int takes_class(Java *j, Name *method, int count) {
  for (int i = 0; method->parameters && !method->declaring->prefix && i < count; i++) {
    if (!strncmp(parameter_kind(j, method, i, count), "Class<", 6)) {
      return 1;
    }
  }
  return 0;
}

static int reference_kind(const char *kind) {
  return *kind && !numeric_rank(kind) && strcmp(kind, "boolean") &&
         strcmp(kind, "void");
}

static const char *storage_type(Java *j, const char *kind) {
  size_t length = strlen(kind), n = length;
  while (n > 2 && kind[n - 1] == ']') {
    n -= 2;
  }
  return format(j, "%s%s", mapped_type(j, piece(j, kind, n)), kind + n);
}

/* A Java reference can always be null, which the types of a library state. */
static void non_null(Java *j, const char *kind) {
  if (reference_kind(kind) && !token_is(&j->l, "==") && !token_is(&j->l, "!=") &&
      !token_is(&j->l, "=") && !token_is(&j->l, "?")) {
    write_word(j, "!");
  }
}

static const char *slot_signature(Java *j, Name *method) {
  const char *out = "";
  for (Name *p = method->arguments; p; p = p->next) {
    out = format(j, "%s%s%s", out, *out ? "," : "", p->type);
  }
  return out;
}

/* The entry's name for a library member, which may depend on the overload. */
static const char *member_slot(Java *j, Name *member, int call) {
  Name *needs = lookup(member->declaring->needs, member->name);
  if (needs && !lookup(j->needed, needs->type)) {
    declare(j, &j->needed, needs->type, NULL, 0);
  }
  const char *name = NULL, *signature = call ? slot_signature(j, member) : NULL;
  for (Name *s = lookup(member->declaring->slots, member->name); s;
       s = lookup(s->next, member->name)) {
    if (!call != !s->signature) {
      continue;
    }
    if (!call || !strcmp(s->signature, signature)) {
      return s->overload;
    }
    if (!strcmp(s->signature, "*")) {
      name = s->overload;
    }
  }
  return name ? name
         : member->is_method && !member->declaring->prefix
             ? method_slot(j, member->declaring, member)
         : member->overload ? member->overload
         : member->is_field ? field_storage(j, member->declaring, member)
                            : member->name;
}

static const char *lambda_parameter_kind(Java *j, int index);

/* Whether the result of METHOD depends on a type that only its lambdas show. The
 * generated source has one type for all functions, which does not tell it. */
static int shown_by_lambda(Java *j, Name *method, int count) {
  int shown = 0;
  for (const char *text = method->parameters ? method->type : ""; *text && !shown;) {
    size_t n = strcspn(text, "<>,[]");
    shown = n && lookup(method->parameters, piece(j, text, n));
    text += n ? n : 1;
  }
  int functions = 0;
  for (int i = 0; shown && !method->declaring->prefix && i < count; i++) {
    functions |= functional_method(j, parameter_kind(j, method, i, count)) != NULL;
  }
  return functions;
}

/* Whether argument INDEX of METHOD keeps the class of a number. A collection of Floats
 * holds plain numbers, which a search in it must get too, though its parameter is an
 * Object. */
static int keeps_class(Java *j, Name *method, const char *receiver, int index,
                       const char *parameter) {
  if (!any_kind(j, parameter)) {
    return 1;
  }
  int values = kind_argument(j, receiver, 1) && strstr(method->name, "Value") != NULL;
  const char *held = kind_argument(j, receiver, values);
  int holds_any = held && any_kind(j, held);
  if (method->declaring->prefix) {
    return !held || holds_any || method->is_static ||
           !any_kind(j, method->original
                            ? parameter_kind(j, method->original, index, index + 1)
                            : "Object");
  }
  const Name *declared = method->original ? method->original : method;
  const Name *p = declared->arguments;
  for (int i = 0; p && p->next && i < index; i++) {
    p = p->next;
  }
  return !shipped_kind(j, method->declaring->name) || !p || !p->type ||
         strncmp(p->type, "Object", 6) || holds_any || (!held && !method->is_static);
}

/* Whether the variable of METHOD extends one of its class that stands for Object, as
 * in <T extends K> get(T key). */
static int bound_to_any(Java *j, const char *receiver, const Name *method,
                        const Name *variable) {
  const Name *declared = method->original ? method->original : method;
  variable = lookup(declared->parameters, variable->name);
  return variable && variable->type &&
         lookup(method->declaring->parameters, variable->type) &&
         any_kind(j, with_arguments(j, method->declaring, receiver, variable->type));
}

/* Whether the lambda without parameters that starts here gives a value, or -1. */
static int lambda_gives(Java *j) {
  Java trial = *j;
  Source output = *j->normalized;
  trial.normalized = &output; /* Nothing of this stays. */
  trial.buffer = NULL;
  trial.length = trial.capacity = 0;
  expect(&trial, "(");
  expect(&trial, ")");
  expect(&trial, "->");
  int value = 0;
  if (!token_is(&trial.l, "{")) {
    const char *kind = operation(&trial, 2);
    return *kind ? strcmp(kind, "void") != 0 : -1;
  }
  for (int depth = 0; token_is(&trial.l, "{") || depth;) {
    int returns = token_is(&trial.l, "return"), lambda = token_is(&trial.l, "->");
    depth += token_is(&trial.l, "{");
    depth -= token_is(&trial.l, "}");
    lex_next(&trial.l);
    if (lambda && token_is(&trial.l, "{")) {
      skip_body(&trial); /* What an inner lambda returns is its own. */
    }
    value |= returns && !token_is(&trial.l, ";");
    if (!depth || trial.l.token.kind == TOK_END) {
      break;
    }
  }
  return value;
}

/* Whether METHODS take a lambda as argument INDEX both with and without a value. */
static int lambda_choice(Java *j, Name *methods, int index, int count) {
  int kinds = 0;
  for (Name *m = methods; m; m = m->next) {
    const char *formal = fits(m, count) ? parameter_kind(j, m, index, count) : "";
    Name *method = *formal ? functional_method(j, formal) : NULL;
    if (method && !method->arguments) {
      kinds |= strcmp(method->type, "void") ? 1 : 2;
    }
  }
  return kinds == 3;
}

/* The end of what is written, without the line breaks after it: TypeScript reads no
 * "as" on a new line. */
static size_t line_end(Java *j) {
  size_t end = j->length;
  while (end && (j->buffer[end - 1] == ' ' || j->buffer[end - 1] == '\n')) {
    end--;
  }
  return end;
}

/* Write the arguments of a call, and the selected name before them. CALLED
 * replaces that name. Returns the kind of the result. */
static const char *typed_call(Java *j, const char *receiver, const char *name,
                              const char *called) {
  Name *methods = NULL;
  collect_members(j, receiver, name, 1, &methods, 0);
  int lambda, count = count_arguments(j, &lambda);
  size_t start = j->length, last = 0;
  const char *kinds[ARGUMENT_LIMIT];
  size_t starts[ARGUMENT_LIMIT], ends[ARGUMENT_LIMIT];
  if (count > ARGUMENT_LIMIT) {
    error(j, "too many arguments");
  }
  expect(j, "(");
  write_word(j, "(");
  for (int i = 0; i < count; i++) {
    if (i) {
      expect(j, ",");
      write_word(j, ",");
    }
    int parameters = lambda_parameters(j);
    if (parameters != LAMBDA_NONE) {
      const char *target = NULL, *formal = "";
      const char *given[] = {lambda_parameter_kind(j, 0), lambda_parameter_kind(j, 1)};
      Name *chosen = NULL;
      j->written = NULL;
      int gives =
          !parameters && lambda_choice(j, methods, i, count) ? lambda_gives(j) : -1;
      for (Name *m = methods; m && !target; m = m->next) {
        chosen = m;
        formal = fits(m, count) ? parameter_kind(j, m, i, count) : "";
        const char *kind = *formal ? lambda_kind(j, m, kinds, i, formal, given) : "";
        Name *method = *kind ? functional_method(j, kind) : NULL;
        if (method &&
            (parameters == LAMBDA_REFERENCE ||
             names_count(method->arguments) == parameters) &&
            (gives < 0 || gives == (strcmp(method->type, "void") != 0))) {
          target = kind;
        }
      }
      if (!target) {
        error(j, format(j, "%s takes no such lambda", name));
      }
      j->written = NULL;
      const Name *open = functional_method(j, formal);
      j->open_lambda =
          open && open->type && lookup(chosen->parameters, open->type) != NULL;
      starts[i] = j->length;
      expression(j, target);
      kinds[i] = lambda_kind(j, chosen, kinds, i, formal, given);
      ends[i] = line_end(j);
      continue;
    }
    size_t value = last = j->length;
    int null = token_is(&j->l, "null") && (after(j, ",") || after(j, ")"));
    const char *expected = j->expected, *wanted = NULL, *none[] = {NULL, NULL};
    j->written = NULL; /* What an earlier lambda gave says nothing here. */
    for (Name *m = methods; j->l.token.kind == TOK_NAME && m && !wanted; m = m->next) {
      if (fits(m, count)) {
        const char *formal = parameter_kind(j, m, i, count);
        wanted = lambda_kind(j, m, kinds, i, formal, none);
      }
    }
    j->expected = wanted ? wanted : expected;
    kinds[i] = operation(j, 2);
    j->expected = expected;
    if (null) {
      wrap(j, value, "(", "as any)");
      kinds[i] = "null";
    }
    starts[i] = value;
    ends[i] = line_end(j);
  }
  expect(j, ")");
  Name *best = NULL;
  int score = -1;
  for (Name *m = methods; m; m = m->next) {
    if (!fits(m, count)) {
      continue;
    }
    /* Variable arguments count only when nothing else takes the arguments. */
    int sum = m->variadic ? 0 : 1000;
    for (int i = 0; i < count; i++) {
      int null = !strcmp(kinds[i], "null"), arity = names_count(m->arguments), fit = 0;
      if (!null && m->variadic && i == arity - 1 && count == arity) {
        /* An array can be all of the variable arguments at once. */
        m->spread = 1;
        fit = *kinds[i] ? accepts(j, m, parameter_kind(j, m, i, count), kinds[i]) : 0;
        m->spread = fit != 0;
        sum += fit && sum >= 0 ? 999 : 0;
      }
      if (!fit) {
        const char *parameter = parameter_kind(j, m, i, count);
        fit = null ? reference_kind(parameter) : accepts(j, m, parameter, kinds[i]);
        /* Object is a less exact type for an array than variable arguments are. */
        size_t n = strlen(kinds[i]);
        if (fit && n > 2 && kinds[i][n - 1] == ']' && !strchr(parameter, '[')) {
          sum -= 8;
        }
      }
      sum = fit ? sum + fit * 2 : -1000;
    }
    if (sum > score || !best) {
      score = sum;
      best = m;
    }
  }
  j->chosen = best ? best->original : NULL;
  if (best && best->spread && !best->declaring->prefix) {
    /* A method called NAME$array uses the array that it gets, not its elements. */
    Name *whole = NULL;
    collect_members(j, receiver, format(j, "%s$array", name), 1, &whole, 0);
    if (whole) {
      best = whole;
    } else {
      wrap(j, last, "...", "");
    }
  }
  /* Whether the place of the result shows its type arguments. */
  int placed = best && best->parameters && j->expected && *best->type &&
               !token_is(&j->l, ".") && strchr(j->expected, '<') &&
               class_of(j, best->type) &&
               class_of(j, best->type) == class_of(j, j->expected);
  for (int i = count; best && i--;) {
    const char *parameter = parameter_kind(j, best, i, count);
    library_argument(j, best, parameter, starts[i], ends[i], kinds[i]);
    if (functional_object(j, parameter, kinds[i])) {
      wrap(j, ends[i], " as any)", "");
      wrap(j, starts[i], "(", "");
    }
    if (holds_box(j, kinds[i]) &&
        (plain_kind(parameter) ||
         (box_object(j, kinds[i]) && strcmp(parameter, "Number")))) {
      ends[i] += unbox_part(j, starts[i], ends[i], kinds[i]);
      kinds[i] = unboxed_kind(j, kinds[i]) ? unboxed_kind(j, kinds[i]) : kinds[i];
    }
    const Name *variable = lookup(best->parameters, parameter);
    const char *wanted = NULL;
    if (variable) {
      /* Arguments of several classes make the collection one of any object. */
      const char *none[] = {NULL, NULL};
      const char *made = lambda_kind(j, best, kinds, count, parameter, none);
      wanted = placed ? argument_of(j, best->type, j->expected, parameter) : NULL;
      if (wanted && functional_object(j, wanted, kinds[i])) {
        wrap(j, ends[i], " as any)", "");
        wrap(j, starts[i], "(", "");
      }
      parameter = (wanted && !strcmp(wanted, "Object")) || !strcmp(made, "Object") ||
                          bound_to_any(j, receiver, best, variable)
                      ? "Object"
                  : (wanted && !strcmp(wanted, "Number")) || !strcmp(made, "Number")
                      ? "Number"
                      : parameter;
    }
    if (variable && !i && count > 1 && best->declaring->prefix && best->variadic &&
        !wanted && any_kind(j, parameter) && !number_box(j, parameter, kinds[i])) {
      wrap(j, ends[i], " as any)", "");
      wrap(j, starts[i], "(", "");
    }
    const char *pair = NULL;
    if (takes_pairs(j, best)) {
      const Name *v = i % 2 ? best->parameters->next : best->parameters;
      pair = placed ? argument_of(j, best->type, j->expected, v->name) : NULL;
      pair = pair ? pair : pair_argument(j, kinds, count, i % 2);
    }
    const char *number = keeps_class(j, best, receiver, i, parameter) ||
                                 (pair && !strcmp(pair, "Object"))
                             ? number_box(j, parameter, kinds[i])
                             : NULL;
    if (number) {
      wrap(j, ends[i], ")", "");
      wrap(j, starts[i], format(j, "$boxNumber('%s',", number), "");
    }
    if (floating(parameter) && !strcmp(kinds[i], "long") && big_longs(j)) {
      wrap(j, ends[i], ")", "");
      wrap(j, starts[i], "Number(", "");
      kinds[i] = "double";
    }
  }
  const char *written = called ? called : best ? member_slot(j, best, 1) : name;
  j->callee = best;
  if (called && best && best->declaring->prefix && !strcmp(name, "new")) {
    const char *factory = member_slot(j, best, 1);
    j->factory = strcmp(factory, "new") ? factory : NULL;
  }
  if (best && best->declaring->prefix && !strcmp(name, "forName") &&
      strstr(best->declaring->name, "ClassReflection")) {
    /* A class object knows the classes of the program. */
    write_word(j, format(j, ",%s", class_object(j, "String")));
  }
  if (best && (takes_class(j, best, count) || mixes_kinds(j, best, kinds, count))) {
    written = typed_arguments(
        j, written, declared_order(j, best, inferred_arguments(j, best, kinds, count)));
  }
  /* What no argument shows is what the place of the result expects. */
  int expected = best && best->parameters && j->expected && *best->type &&
                 !token_is(&j->l, ".") && class_of(j, best->type) &&
                 class_of(j, best->type) == class_of(j, j->expected);
  const char *none[] = {NULL, NULL};
  if (expected && !count && !best->declaring->prefix && !called &&
      strchr(j->expected, '<') && !strchr(j->expected, '?')) {
    written = typed_arguments(
        j, written,
        declared_order(j, best,
                       lambda_arguments(j, best, kinds, count, best->type, none)));
  }
  if (*written == '=') {
    /* The entry has only a field for what Java also gives through a method. */
    j->length = start;
    write_word(j, written + 1);
  } else {
    wrap(j, start, written, ")");
  }
  j->lambda_result = best && shown_by_lambda(j, best, count);
  j->variable_result = best && returns_variable(best);
  if (expected) {
    return lambda_kind(j, best, kinds, count, best->type, none);
  }
  return best ? inferred(j, best, kinds, count, best->type) : "";
}

/* ---- Names in scope ---- */

static const char *own_kind(Java *j, const Name *class) {
  const char *arguments = "";
  for (Name *p = class->parameters; p; p = p->next) {
    arguments = format(j, "%s%s%s", p->name, *arguments ? "," : "", arguments);
  }
  return *arguments ? format(j, "%s<%s>", class->name, arguments) : class->name;
}

static const char *static_name(Java *j, Name *class) {
  return class->prefix || class->home ? library_value(j, class)
         : class->is_interface        ? format(j, "$static$%s", class->name)
                                      : class->name;
}

/* A class with a static block starts when the program first uses one of its fields. Its
 * methods and constructors start it themselves, so code in the class need not. WRITTEN
 * is CLASS in the output. */
static const char *started_class(Java *j, Name *class, const Name *field,
                                 const char *written) {
  Name *inside = j->descriptor;
  while (inside && inside->lexical && inside->is_local) {
    inside = inside->lexical;
  }
  if (!class->lazy || !field || !field->is_field || !field->is_static ||
      field->is_constant ||
      (inside && !class->home && !strcmp(inside->name, class->name))) {
    return written;
  }
  return format(j, "(%s.$state === 2 ? %s : %s.$start())", written, written, written);
}

/* The instance of an enclosing class, from the class that is being written. */
static const char *enclosing_instance(Java *j, const Name *wanted) {
  const char *path = "this";
  Name *captured = NULL;
  for (Name *class = j->descriptor; class != wanted; class = class->lexical) {
    if (!class || !path) {
      return NULL;
    }
    if (class->is_local) {
      captured = class;
      path = format(j, "$self%u", class->self);
    } else {
      path = class->outer ? format(j, "%s.$outer", path) : NULL;
    }
  }
  if (captured) {
    captured->captures_self = 1;
  }
  return path;
}

/* A nested class that CLASS declares or inherits, by its simple name. */
static const char *nested_class(Java *j, Name *class, const char *name,
                                unsigned depth) {
  if (!class || depth > 60) {
    return NULL;
  }
  if (class->prefix) {
    Name *nested = lookup(j->libraries->classes, format(j, "%s.%s", class->name, name));
    if (nested) {
      return library_name(j, nested);
    }
  } else {
    Name *nested = lookup(class->nested, name);
    if (nested && class->home) {
      nested = lookup(class->home->units, nested->type);
      return nested ? library_name(j, nested) : NULL;
    }
    if (nested) {
      return nested->type;
    }
  }
  const char *base = class->base;
  if (base) {
    const char *found =
        nested_class(j, class_of(j, seen_kind(j, class, base)), name, depth + 1);
    if (found) {
      return found;
    }
  }
  for (Name *i = class->interfaces; i; i = i->next) {
    const char *found =
        nested_class(j, class_of(j, seen_kind(j, class, i->name)), name, depth + 1);
    if (found) {
      return found;
    }
  }
  return NULL;
}

/* ---- Imports ---- */

static Name *import_library(Java *j, Name *class, const char *simple) {
  spelling(j, class, simple)->type = simple;
  j->declared_types->library = class;
  return class;
}

/* Bind each name that only an import of a whole library package can supply. */
static void wildcard_types(Java *j) {
  int needed = 0;
  for (Name *scope = j->imports; scope; scope = scope->next) {
    library_class(j, format(j, "%s.", scope->name));
    needed |= j->libraries->classes != NULL || !strncmp(scope->name, "java.", 5);
  }
  if (!needed) {
    return;
  }
  Name *seen = NULL;
  int depth = 0;
  for (Lexer scan = j->l; scan.token.kind != TOK_END; lex_next(&scan)) {
    depth += token_is(&scan, "{");
    depth -= token_is(&scan, "}");
    if (!depth && names_class(&scan)) {
      lex_next(&scan);
      if (!lookup(seen, scan.token.text)) {
        declare(j, &seen, scan.token.text, NULL, 0);
      }
    }
  }
  int selector = 0;
  for (Lexer scan = j->l; scan.token.kind != TOK_END; lex_next(&scan)) {
    const char *name = scan.token.text;
    if (scan.token.kind != TOK_NAME || selector || *name < 'A' || *name > 'Z' ||
        lookup(seen, name) || lookup(j->declared_types, name)) {
      selector = token_is(&scan, ".");
      continue;
    }
    declare(j, &seen, name, NULL, 0);
    size_t at = scan.token.start;
    if (source_import(j, j->package ? format(j, "%s.%s", j->package, name) : name,
                      at)) {
      continue;
    }
    for (Name *scope = j->imports; scope; scope = scope->next) {
      const char *full = format(j, "%s.%s", scope->name, name);
      Name *class = lookup(j->libraries->classes, full);
      if (!class && !strncmp(full, "java.", 5) && !library_file(j, full) &&
          sdk_class(j, full)) {
        Name *members = NULL;
        binding(j, full, name, at, &members);
        declare(j, &j->declared_types, name, full, 0);
        j->declared_types->members = members;
        break;
      }
      if (class) {
        Name *members = NULL;
        binding(j, class->name, name, at, &members);
        declare(j, &j->declared_types, name, class->name, 0);
        import_library(j, class, name);
        break;
      }
    }
  }
}

/* Imports of the classes that no import of this source names. */
static void library_imports(Java *j) {
  for (Name *s = j->spelled->classes; s; s = s->next) {
    Name *class = s->library;
    int alias = s->type && !strncmp(s->type, "$$", 2);
    if (!s->used || (!alias && (!class->home || lookup(j->declared_types, s->type)))) {
      continue;
    }
    int referenced = s->type && lookup(j->qualified, s->type) != NULL;
    int nested = s->type && strchr(s->type, '$') != NULL;
    for (Reference *r = j->references; r && !nested && !referenced; r = r->next) {
      referenced = !strcmp(r->token.text, s->type) && (r->runtime || s->used < 2);
    }
    if (!referenced) {
      const char *name = class->home ? class->name : strrchr(class->name, '.') + 1;
      emit_import(j, alias ? format(j, "%s as %s", name, s->type) : name,
                  class->home ? class->container : class->type, s->used & 2);
    }
  }
}

/* ---- Classes of this source ---- */

static void class_names(Java *j);
static void record_header(Java *j);
static void enum_constants(Java *j);
static void enum_methods(Java *j);

/* What the modifiers of a class do not say. */
static void class_access(Name *class, int is_static) {
  class->access |= (class->is_interface ? 512 + 1024 : 0) |
                   (class->is_annotation ? 8192 : 0) |
                   (class->is_enum     ? 16 + 16384
                    : class->is_record ? 16
                                       : 0) |
                   (is_static ? 8 : 0) |
                   (class->lexical && class->lexical->is_interface ? 1 + 8 : 0);
}

static void scan_class(Java *j, Name *nested) {
  Java scope = *j;
  int interface = take(j, "interface"), record = !interface && take(j, "record");
  int enumeration = !interface && !record && take(j, "enum");
  if (!interface && !record && !enumeration) {
    expect(j, "class");
  }
  const char *simple = identifier(j);
  j->owner = nested ? nested->name : simple;
  declare(j, &j->units, j->owner, NULL, 0);
  Name *class = j->descriptor = j->units;
  class->simple = simple;
  class->lexical = scope.descriptor;
  class->outer = nested ? nested->outer : NULL;
  class->is_interface = interface;
  class->is_enum = enumeration;
  class->is_record = record;
  class->is_abstract = scope.abstract;
  class->annotations = scope.annotations;
  if (scope.declares_annotation) {
    annotation_traits(class, scope.annotations);
  }
  class->access = scope.access;
  class_access(class, nested && nested->is_static);
  j->members = j->type_parameters = j->locals = NULL;
  parameterized(j, j->owner, 1);
  outer_parameters(j, class->outer, "");
  class->parameters = j->type_parameters;
  if (record) {
    record_header(j);
  }
  if (take(j, "extends")) {
    do {
      const char *base = type(j);
      if (interface) {
        declare(j, &class->interfaces, base, NULL, 0);
      } else {
        class->base = base;
      }
    } while (take(j, ","));
  }
  if (take(j, "implements")) {
    do {
      declare(j, &class->interfaces, type(j), NULL, 0);
    } while (take(j, ","));
  }
  while (!take(j, "{")) {
    if (j->l.token.kind == TOK_END) {
      error(j, "expected '{'");
    }
    next(j);
  }
  class->body = source_alloc(j->l.source->arena, sizeof *class->body);
  *class->body = (Deferred){.start = j->l};
  if (enumeration) {
    enum_constants(j);
  }
  class_names(j);
  for (Name *c = class->components; c; c = c->next) {
    declare(j, &j->members, c->name, c->type, 0);
    j->members->is_method = 1;
  }
  if (enumeration) {
    enum_methods(j);
  }
  class->members = j->members;
  for (Deferred *part = class->deferred; part; part = part->next) {
    if (part->nested) {
      j->l = part->start;
      modifiers(j);
      scan_class(j, part->nested);
    }
  }
  Name *units = j->units;
  *j = scope;
  j->units = units;
}

/* Java uses a class before its declaration, so learn all members first. */
static void scan_units(Java *j) {
  for (Lexer look = j->l; look.token.kind != TOK_END;) {
    int names = names_class(&look);
    lex_next(&look);
    if (names && look.token.kind == TOK_NAME) {
      declare(j, &j->own_names, look.token.text, NULL, 0);
    }
  }
  Java scan = *j;
  scan.normalized = NULL;
  scan.buffer = NULL;
  scan.capacity = scan.length = 0;
  while (scan.l.token.kind != TOK_END) {
    modifiers(&scan);
    if (take(&scan, ";")) {
      continue;
    }
    if (!names_class(&scan.l)) {
      break;
    }
    Lexer start = scan.l;
    scan_class(&scan, NULL);
    scan.l = start;
    while (scan.l.token.kind != TOK_END && !token_is(&scan.l, "{")) {
      next(&scan);
    }
    skip_body(&scan);
  }
  j->units = scan.units;
}

/* ---- Other sources ---- */

/* The classes of another file, with their members. Names in it have their own scope.
 * Its header gives the names that it imports. */
#include "written_names.h"

static Java *file_header(Java *j, const char *file) {
  Arena *arena = j->l.source->arena;
  Source *source = source_alloc(arena, sizeof *source);
  *source = (Source){.path = file, .arena = arena};
  source->text = frontend_read_source(j->frontend, file, &source->length);
  Java *unit = source_alloc(arena, sizeof *unit);
  Spellings *spelled = source_alloc(arena, sizeof *spelled);
  *spelled = (Spellings){0};
  *unit = (Java){.l = {.source = source, .rules = &java_lexer_rules},
                 .frontend = j->frontend,
                 .original = source,
                 .libraries = j->libraries,
                 .spelled = spelled};
  unicode_input(unit);
  explicit_types(unit);
  inner_annotations(unit);
  next(unit);
  if (take(unit, "package")) {
    path(unit, 0);
  }
  module_graph(unit);
  while (take(unit, "import")) {
    path(unit, 1);
  }
  return unit;
}

static Java *source_file(Java *j, const char *file) {
  Name *known = lookup(j->libraries->sources, file);
  if (known) {
    return known->home;
  }
  Java *unit = file_header(j, file);
  declare(j, &j->libraries->sources, file, NULL, 0);
  j->libraries->sources->home = unit;
  written_names(unit);
  wildcard_types(unit);
  scan_units(unit);
  for (Name *class = unit->units; class; class = class->next) {
    class->home = unit;
    class->container = file;
  }
  return unit;
}

/* The file that declares a top-level class, by the name this source can use. */
static const char *class_file(Java *j, const char *top) {
  Name *declared = lookup(j->declared_types, top);
  size_t at = j->l.token.start;
  if (declared) {
    return declared->type ? source_import(j, declared->type, at) : NULL;
  }
  const char *file =
      source_import(j, j->package ? format(j, "%s.%s", j->package, top) : top, at);
  for (Name *scope = j->imports; scope && !file; scope = scope->next) {
    file = source_import(j, format(j, "%s.%s", scope->name, top), at);
  }
  /* import Outer.Inner does not name Outer, but the full name of Inner does. */
  size_t length = strlen(top);
  for (Name *inner = j->nested_imports; inner && !file; inner = inner->next) {
    if (!strncmp(inner->type, top, length) && inner->type[length] == '$') {
      file = inner->container;
    }
  }
  return file ? file : language_class(j, top);
}

/* A class that another file declares, by the name this source can use. */
static Name *source_class(Java *j, const char *name) {
  Name *known = lookup(j->spelled->resolved, name);
  if (known) {
    return known->library;
  }
  declare(j, &j->spelled->resolved, name, NULL, 0);
  known = j->spelled->resolved;
  if (strchr(name, '.') || *name < 'A' || *name > 'Z' || lookup(j->units, name)) {
    return NULL;
  }
  const char *file = class_file(j, piece(j, name, strcspn(name, "$")));
  if (file) {
    known->library = lookup(source_file(j, file)->units, name);
    if (!known->library) {
      known->name = ""; /* The file can still be in the middle of its first reading. */
    }
  }
  return known->library;
}

/* A class of java.util that this source need not import, since a library uses it. */
static Name *jdk_class(Java *j, const char *name) {
  const char *file =
      shipped_package(name) || uses_library(j) ? library_file(j, name) : NULL;
  return file ? lookup(source_file(j, file)->units, strrchr(name, '.') + 1) : NULL;
}

/* Outer.Nested of another file is one exported class there. */
/* The name of a class inside CLASS. INNER is the entry of one that is still unread. */
static const char *inner_class(Java *j, Name *class, const char *name, Name **inner) {
  *inner = lookup(class->inner, name);
  const char *found = nested_class(j, class, name, 0);
  return found ? found : *inner ? (*inner)->type : NULL;
}

/* Put a class of a library or of another file at the current token. */
static void name_class(Java *j, Name *class) {
  j->l.token.text = library_name(j, class);
  if (!own_module(j, class)) {
    spelling(j, class, NULL)->used |= class->is_interface ? 1 : 2;
  }
}

static void name_nested(Java *j, const char *nested) {
  Name *class = class_of(j, nested);
  if (class && class->home) {
    name_class(j, class);
  } else {
    j->l.token.text = nested;
  }
}

static int imported_nested(Java *j) {
  Name *use = lookup(j->nested_imports, j->l.token.text);
  if (!use || lookup(j->locals, use->name) || lookup(j->members, use->name)) {
    return 0;
  }
  Name *class = lookup(source_file(j, use->container)->units, use->type);
  if (!class) {
    error(j, "the imported class does not exist");
  }
  name_class(j, class);
  return 1;
}

static int nested_source(Java *j) {
  const char *name = j->l.token.text;
  if (lookup(j->locals, name) || lookup(j->members, name)) {
    return 0;
  }
  const char *found = name;
  Name *class = class_of(j, name), *inner = NULL;
  for (Name *around = j->descriptor; around && !class && !inner;
       around = around->lexical) {
    found = inner_class(j, around, name, &inner);
    class = found ? class_of(j, found) : NULL;
  }
  int steps = 0;
  while ((class || inner) && after(j, ".")) {
    Lexer look = j->l;
    lex_next(&look);
    lex_next(&look);
    found = look.token.kind == TOK_NAME
                ? inner_class(j, class ? class : inner, look.token.text, &inner)
                : NULL;
    if (!found) {
      break;
    }
    next(j);
    next(j);
    class = class_of(j, found);
    name_nested(j, found);
    steps++;
  }
  return steps != 0;
}

/* ---- Uses in expressions ---- */

/* Whether KIND has methods called NAME both of its own and of its objects. Only the
 * arguments tell which of them a call means. */
static int mixed_methods(Java *j, const char *kind, const char *name) {
  Name *methods = NULL;
  collect_members(j, kind, name, 1, &methods, 0);
  for (Name *m = methods; m; m = m->next) {
    if (m->is_static != methods->is_static) {
      return 1;
    }
  }
  return 0;
}

/* Where an object of a library keeps the field MEMBER of RECEIVER, if its entry does
 * not tell, or NULL. */
static const char *kept_field(Java *j, const char *receiver, const Name *member) {
  Name *class = class_of(j, receiver);
  const Name *slot = NULL;
  for (int i = 0; i < 60 && class && !slot && !member->is_method; i++) {
    slot = class->prefix ? lookup(class->slots, member->name) : NULL;
    class = class->base ? class_of(j, seen_kind(j, class, class->base)) : NULL;
  }
  return slot && !slot->signature && !strncmp(slot->overload, "__", 2) ? slot->overload
                                                                       : NULL;
}

/* The rest of a use, after the expression that owns the member. */
static const char *member_use(Java *j, const char *receiver, Name *member) {
  const char *kind;
  if (token_is(&j->l, "(")) {
    kind = typed_call(j, receiver, member->name, NULL);
  } else {
    /* A subclass in a library can keep the field of its base in another place. */
    Name *seen = class_of(j, receiver),
         *own = seen && seen->prefix ? lookup(seen->slots, member->name) : NULL;
    const char *kept = kept_field(j, receiver, member);
    write_word(j, kept                     ? kept
                  : own && !own->signature ? own->overload
                                           : member_slot(j, member, 0));
    kind = member->type;
    j->variable_result = returns_variable(member);
  }
  if (member->declaring->prefix) {
    non_null(j, kind);
    j->library_member = 1;
  }
  return kind;
}

static int captured_local(Java *j, const Name *local) {
  Name *captures = j->descriptor ? j->descriptor->captures : NULL;
  for (Name *n = j->locals; n && n != captures; n = n->next) {
    if (n == local) {
      return 0;
    }
  }
  return captures != NULL;
}

/* A simple name that is not a local variable: a member of this class or of an
 * enclosing one, an inherited member, or a static import from a library. */
static const char *scoped_name(Java *j, const char *name) {
  j->library_member = j->loose_dot = 0;
  const char *inherited = interface_call(j);
  if (inherited) {
    return inherited;
  }
  static const char *const words[] = {"this", "super", "true", "false", "null"};
  for (int i = 0; i < 5; i++) {
    if (!strcmp(name, words[i])) {
      return NULL;
    }
  }
  int call = after(j, "("), selected = after(j, ".");
  Name *local = call ? NULL : lookup(j->locals, name);
  if (local && !captured_local(j, local)) {
    return NULL;
  }
  if (selected && !local) {
    Lexer look = j->l;
    lex_next(&look);
    lex_next(&look);
    for (Name *class = j->descriptor; token_is(&look, "this") && class;
         class = class->lexical) {
      if (!strcmp(class->simple, name) || !strcmp(class->name, name)) {
        next(j);
        next(j);
        next(j);
        const char *path = enclosing_instance(j, class);
        write_word(j, path ? path : "this");
        return own_kind(j, class);
      }
    }
  }
  for (Name *class = j->descriptor; class; class = class->lexical) {
    const char *kind = own_kind(j, class);
    Name *member = find_member(j, kind, name, call);
    if (local && class != j->descriptor) {
      return NULL;
    }
    if (!member) {
      continue;
    }
    /* Storage names of components come later. A method of this class can have the name
     * of an inherited field. */
    if (class == j->descriptor && !local && !call && own_field(j->members, name)) {
      return NULL;
    }
    next(j);
    size_t start = j->length;
    const char *result = NULL;
    int mixed = call && mixed_methods(j, kind, name);
    if (mixed) {
      result = member_use(j, kind, member);
      member = j->callee ? j->callee : member;
    }
    const char *owner = member->is_static
                            ? started_class(j, member->declaring, member,
                                            static_name(j, member->declaring))
                            : enclosing_instance(j, class);
    owner = format(j, "%s.", owner ? owner : "this");
    if (mixed) {
      wrap(j, start, owner, "");
      return result;
    }
    write_word(j, owner);
    size_t dot = j->length;
    while (j->buffer[--dot] != '.') {
    }
    result = member_use(j, kind, member);
    j->loose_dot = kept_field(j, kind, member) ? dot : 0;
    return result;
  }
  Name *import = lookup(j->static_imports, name);
  Name *class = import ? class_of(j, import->type) : NULL;
  Name *member =
      class && class->prefix ? find_member(j, import->type, name, call) : NULL;
  if (!member) {
    return NULL;
  }
  next(j);
  write_word(j, library_value(j, member->declaring));
  write_word(j, ".");
  return member_use(j, import->type, member);
}

/* A static member belongs to the class that declares it, which the class written from
 * START may only inherit it from. */
static void inherited_static(Java *j, size_t start, const char *kind,
                             const char *name) {
  Name *class = class_of(j, kind);
  Name *member = class ? find_member(j, kind, name, token_is(&j->l, "(")) : NULL;
  if (member && member->is_static && member->declaring != class &&
      (member->declaring->prefix || member->declaring->is_interface ||
       member->is_field)) {
    const char *owner =
        started_class(j, member->declaring, member, static_name(j, member->declaring));
    j->length = start;
    write_word(j, owner);
  }
}

/* Whether a method NAME of a library class takes or returns a long, whose declared type
 * there has no big integers. */
static int passes_longs(Java *j, const char *kind, const char *name) {
  Name *methods = NULL;
  collect_members(j, kind, name, 1, &methods, 0);
  for (Name *m = methods; m; m = m->next) {
    if (!strncmp(m->type, "long", 4)) {
      return 1;
    }
    for (const Name *p = m->arguments; p; p = p->next) {
      if (!strncmp(p->type, "long", 4)) {
        return 1;
      }
    }
  }
  return 0;
}

/* Whether KIND is a class of the Java library, which has a source. */
static int shipped_kind(Java *j, const char *kind) {
  Name *class = class_of(j, kind);
  return class && !class->prefix && class->home;
}

/* Whether CLASS of a bound library extends a class of the Java library. */
static int extends_source(Java *j, Name *class) {
  while (class && class->prefix) {
    class = class->base ? class_of(j, seen_kind(j, class, class->base)) : NULL;
  }
  return class && class->home;
}

/* A member of a value or type of KIND, or nothing if the class is not known. */
static const char *member_access(Java *j, const char *kind, const char *name) {
  int base = !strcmp(kind, "super") && j->descriptor->base;
  if (base) {
    kind = j->descriptor->base;
  }
  Name *class = class_of(j, kind);
  if (!class) {
    return NULL;
  }
  int call = token_is(&j->l, "(");
  const Name *field = base ? NULL : named_member(class->members, name, 0);
  if (!base && !class->prefix && field && (call || !field->is_field) &&
      reified_declaration(j, class->name) == class) {
    Name *own = named_member(class->members, name, call);
    if (!own->is_method || (!call && !find_member(j, kind, name, 0))) {
      return NULL;
    }
  }
  Name *member = find_member(j, kind, name, call);
  int direct;
  if (!member && call && throwable_base(j, class, &direct)) {
    write_word(j, ".");
    write_word(j, name);
    arguments(j);
    write_word(j, "!");
    return strstr(name, "Message") || !strcmp(name, "toString") ? "String" : "";
  }
  if (!member) {
    static const char *const objects[][2] = {
        {"toString", "String"}, {"hashCode", "int"}, {"equals", "boolean"}};
    for (int i = 0; call && i < 3; i++) {
      if (!strcmp(name, objects[i][0])) {
        write_word(j, ".");
        write_word(j, name);
        arguments(j);
        return objects[i][1];
      }
    }
    return NULL;
  }
  int loose =
      call && class->prefix &&
      (extends_source(j, class) || (big_longs(j) && passes_longs(j, kind, name)));
  loose |= kept_field(j, kind, member) != NULL;
  size_t dot = j->length;
  write_word(j, ".");
  const char *result = member_use(j, kind, member);
  j->loose_dot = loose ? dot : 0;
  j->field_end = !call && class->prefix ? j->length : 0;
  return result;
}

/* The instance that an inner class of OUTER belongs to. */
static const char *outer_instance(Java *j, const Name *outer) {
  for (Name *class = j->descriptor; class; class = class->lexical) {
    if (!strcmp(class->name, outer->name) || subclass_of(j, class->name, outer, 0)) {
      const char *path = enclosing_instance(j, class);
      return path ? path : "this";
    }
  }
  return "this";
}

/* What the constructor of a bound inner class gets before its own arguments. */
static const char *bound_instance(Java *j, const Name *class) {
  Name *outer = class->encloser ? lookup(j->libraries->classes, class->encloser) : NULL;
  return outer ? outer_instance(j, outer) : NULL;
}

/* A class inside a method keeps the instance around it if its body uses it. */
static void capture_instance(Java *j, size_t start, int statement) {
  Name *class = j->last_class;
  if (!class->captures_self) {
    return;
  }
  Name *around = class->lexical;
  const char *kind = around->simple && !strncmp(around->simple, "$anonymous", 10)
                         ? "any"
                         : mapped_type(j, around->name);
  if (statement) {
    wrap(j, start, format(j, "const $self%u: %s = this;", class->self, kind), "");
  } else {
    wrap(j, start, format(j, "(($self%u: %s) => ", class->self, kind), ")(this)");
  }
}

/* What a class that extends a library class names as its base. */
static int bound_class(Java *j, const char *kind) {
  Name *class = class_of(j, kind);
  return class && class->prefix;
}

static const char *library_base(Java *j, const char *kind) {
  const char *storage = mapped_type(j, kind), *arguments = strchr(storage, '<');
  return format(j, "%s%s", library_value(j, class_of(j, kind)),
                arguments ? arguments : "");
}

/* Interfaces that the generated source does not name: the value has the methods. */
static int implemented_by_shape(Java *j, const char *kind) {
  Name *class = class_of(j, kind);
  return class ? class->prefix && !class->type
               : comparable_kind(j, kind) || loose_type(kind) ||
                     !strncmp(kind, "java.util.Comparator", 20) ||
                     !strncmp(kind, "java.util.function.", 19) ||
                     !strcmp(kind, "java.lang.Runnable") ||
                     !strncmp(kind, "java.lang.Iterable", 18) ||
                     !strncmp(kind, "java.util.concurrent.Callable", 29);
}
