/* What crosses between Java code and a library. A library reads arrays and maps of
 * JavaScript and gives streams of its own, and Java has classes for each of these. */

/* The class of java.io that a class of a library extends, perhaps as the base of KIND.
 */
static const char *stream_base(Java *j, const char *kind) {
  int library = 0;
  for (int i = 0; i < 60 && kind; i++) {
    if (library && !strncmp(kind, "java.io.", 8)) {
      return kind;
    }
    Name *class = class_of(j, kind);
    if (!class || (library && !class->prefix)) {
      return class && class->home && class->home->package &&
                     !strcmp(class->home->package, "java.io")
                 ? format(j, "java.io.%s", class->name)
                 : NULL;
    }
    library |= class->prefix != NULL;
    kind = class->base ? seen_kind(j, class, class->base) : NULL;
  }
  return NULL;
}

/* The call that makes a stream of java.io of the class KIND from one of a library, or
 * NULL for another class. */
static const char *stream_entry(Java *j, const char *kind) {
  const char *base = stream_base(j, kind);
  const char *name = base ? base : kind;
  name += !strncmp(name, "java.io.", 8) ? 8 : 0;
  Name *known = base || name != kind ? NULL : class_of(j, kind);
  if (!base && known &&
      (!known->home || !known->home->package ||
       strcmp(known->home->package, "java.io"))) {
    return NULL;
  }
  static const char *const names[][2] = {{"InputStream", "LibraryInput"},
                                         {"Reader", "LibraryReader"},
                                         {"OutputStream", "LibraryOutput"},
                                         {"Writer", "LibraryWriter"}};
  size_t length = strlen(name);
  for (size_t i = 0; i < sizeof names / sizeof *names; i++) {
    size_t end = strlen(names[i][0]);
    if (length < end || strcmp(name + length - end, names[i][0])) {
      continue;
    }
    Name *stream = jdk_class(j, format(j, "java.io.%s", names[i][1])), *around = NULL;
    /* What ByteArrayOutputStream adds, the class of the library has itself. */
    if (length > end && strncmp(name, "ByteArray", 9)) {
      around = jdk_class(j, format(j, "java.io.%s", name));
    }
    if (!stream) {
      return NULL;
    }
    const char *more =
        !around ? "null"
                : format(j,
                         base ? "(s:any,v:any)=>$streamMethods($streamMethods(v,s),"
                                "new %s(%ss))"
                              : "(s:any,v:any)=>new %s(%ss)",
                         library_value(j, around),
                         around->constructors > 1 ? "'$new 0'," : "");
    return format(j, "$library%s(%s,%s,", i < 2 ? "Input" : "Output",
                  library_value(j, stream), more);
  }
  return NULL;
}

/* The call that makes the file or filter KIND of java.io from one of a library or for
 * it, or NULL for another class. */
static const char *file_entry(Java *j, const char *kind, int given) {
  static const char *const names[][2] = {{"java.io.File", "$javaFile"},
                                         {"java.io.FileFilter", "$fileFilter"},
                                         {"java.io.FilenameFilter", "$nameFilter"}};
  Name *class = class_of(j, kind);
  const char *name = class && class->home && class->home->package
                         ? format(j, "%s.%s", class->home->package, class->name)
                         : kind;
  for (size_t i = given; i < (given ? 3 : 1); i++) {
    if (!strcmp(name, names[i][0])) {
      Name *file = jdk_class(j, "java.io.File");
      j->file_entries = 1;
      return file ? format(j, "%s(%s,", names[i][1], library_value(j, file)) : NULL;
    }
  }
  return NULL;
}

/* Whether KIND is the class NAME of java.util or java.lang. */
static int java_kind(Java *j, const char *kind, const char *name) {
  Name *class = class_of(j, kind);
  if (class && class->home) {
    return !strcmp(class->name, name);
  }
  kind += !strncmp(kind, "java.util.", 10) || !strncmp(kind, "java.lang.", 10) ? 10 : 0;
  size_t n = strcspn(kind, "<");
  return n == strlen(name) && !strncmp(kind, name, n);
}

static int library_kind_of(Java *j, const char *kind) {
  Name *class = class_of(j, kind);
  return class && class->prefix;
}

/* The call that gives a library the value of java.io of the type KIND, or NULL. */
static const char *given_entry(Java *j, const char *kind) {
  if (stream_entry(j, kind)) {
    return strstr(kind, "Input") || strstr(kind, "Reader") ? "$plainInput("
                                                           : "$plainOutput(";
  }
  return file_entry(j, kind, 1);
}

/* The call that gives Java code the value of a library of the type KIND, or NULL. */
static const char *taken_entry(Java *j, const char *kind) {
  const char *stream = stream_entry(j, kind);
  return stream ? stream : file_entry(j, kind, 0);
}

/* Whether a library and Java code have other objects for a type of METHOD. */
static int crosses_library(Java *j, Name *method) {
  int crosses = taken_entry(j, method->type) != NULL;
  for (Name *p = method->arguments; p && !crosses; p = p->next) {
    crosses = taken_entry(j, p->type) || file_entry(j, p->type, 1);
  }
  return crosses;
}

/* The argument from START to END, of type KIND, for METHOD of a library. */
static void library_argument(Java *j, Name *method, const char *parameter, size_t start,
                             size_t end, const char *kind) {
  if (!method->declaring->prefix || !strcmp(kind, "null")) {
    return;
  }
  const char *before = NULL;
  if (library_kind_of(j, kind)) {
    return;
  }
  if (!strcmp(parameter, "CharSequence")) {
    /* A library reads its texts at once, so it gets the one of this moment. */
    before = strcmp(kind, "String") ? "$sequenceText(" : NULL;
  } else if (java_kind(j, parameter, "Iterable") ||
             java_kind(j, parameter, "Iterator")) {
    /* The entry asks for the iterator as Java does. */
    before = "(";
  } else if (java_kind(j, parameter, "List")) {
    before = "$libraryItems(";
  } else if (java_kind(j, parameter, "Map")) {
    before = "$libraryMap(";
  } else if ((before = given_entry(j, parameter))) {
  } else if (shipped_kind(j, parameter)) {
    before = "(";
  }
  if (before) {
    wrap(j, end, " as any)", "");
    wrap(j, start, before, "");
  }
}

static size_t open_bracket(Java *j, size_t at);

/* KIND is the type of the expression from START, a member that a library declares. */
static void library_result(Java *j, size_t start, const char *kind) {
  if (j->loose_dot) {
    /* The receiver is any value, so that its declared type does not matter. */
    size_t word = start + strspn(j->buffer + start, " ");
    if (!strncmp(j->buffer + word, "super", 5) &&
        word + 5 + strspn(j->buffer + word + 5, " ") == j->loose_dot) {
      size_t open = open_bracket(j, j->loose_dot);
      int none = j->buffer[open + 1 + strspn(j->buffer + open + 1, " ")] == ')';
      wrap(j, open + 1, none ? "this" : "this,", "");
      wrap(j, open, " as any).call", "");
    } else {
      wrap(j, j->loose_dot, " as any)", "");
    }
    wrap(j, start, "(", "");
    j->loose_dot = 0;
    j->lambda_result = 1;
    if (!strcmp(kind, "long")) {
      j->longs = 1;
      wrap(j, start, "$longFrom(", ")");
    }
  }
  if (j->lambda_result) {
    j->lambda_result = 0;
    if (reference_kind(kind)) {
      wrap(j, start, "(",
           !strcmp(kind, "Object")
               ? " as any)"
               : format(j, " as any as %s)", storage_type(j, kind)));
    }
  }
  if (!j->library_member) {
    return;
  }
  j->library_member = 0;
  if (token_is(&j->l, "=") && !after(j, "=")) {
    return;
  }
  const char *array = strchr(kind, '['), *entry;
  Name *class = class_of(j, kind);
  int variable = j->variable_result;
  j->variable_result = 0;
  if (!array && class && variable && (class->prefix || class->is_annotation)) {
    /* The arguments of a class or a call can tell more in Java than in the entry. */
    wrap(j, start, "(", format(j, " as any as %s)", storage_type(j, kind)));

  } else if (!array && token_is(&j->l, ".") && class && !class->prefix &&
             !class->home) {
    /* A class of the program comes from a class object, whose type does not tell it. */
    wrap(j, start, "(", format(j, " as unknown as %s)", storage_type(j, kind)));
  } else if ((entry = taken_entry(j, kind))) {

    wrap(j, start, entry, ")");
  } else if (java_kind(j, kind, "Map") || java_kind(j, kind, "Set")) {
    /* Only such a result needs the classes of java.util. */
    int map = java_kind(j, kind, "Map");
    Name *items = jdk_class(j, map ? "java.util.ArrayList" : "java.util.HashSet"),
         *table = map ? jdk_class(j, "java.util.HashMap") : NULL,
         *live = map ? jdk_class(j, "java.util.LibraryMap") : NULL;
    if (items && table && live) {
      wrap(j, start,
           format(j, "$javaMap(%s,%s,%s,", library_value(j, table),
                  library_value(j, items), library_value(j, live)),
           ")");
    } else if (items && !map) {
      wrap(j, start, format(j, "$javaItems(%s,", library_value(j, items)), ")");
    }
  } else if (locale_type(kind) && !strcmp(kind, "java.util.Locale")) {
    j->locales = 1;
    wrap(j, start, "$javaLocale(", ")");
  } else if (java_kind(j, kind, "Random")) {
    /* Without the class of java.util, the generator keeps the type of the library. */
    Name *random = jdk_class(j, "java.util.Random");
    if (random) {
      wrap(j, start, "($javaRandom(",
           format(j, ") as %s)", library_storage(j, random, kind)));
    }
  } else if (array ? array[2] || reference_kind(piece(j, kind, (size_t)(array - kind)))
                   : java_kind(j, kind, "StringBuilder") ||
                         (*kind && functional_method(j, kind) != NULL)) {
    /* The entry tells more than Java: elements that can be null, or a function. */
    wrap(j, start, "(", format(j, " as unknown as %s)", storage_type(j, kind)));
  }
}
