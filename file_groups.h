/* ---- Files that refer to each other ---- */

/* Java classes may use each other across files in any order. Modules may not, so the
 * files of such a group become one module, that of the first file by name. The
 * others only pass its classes on. */
typedef struct JavaFile {
  struct JavaFile *next, *leader;
  struct JavaFile *first, *member; /* A group in the order of its classes. */
  const char *file;
  unsigned index, low, size;
  int stacked, placed;
  int asks_classes, library; /* Class literals or getClass, and bound libraries. */
  int names_classes;         /* Asks for the name of the class of an object. */
  int tests_arrays;          /* instanceof with an array type. */
  int tests_functions;       /* instanceof with a functional interface of the JDK. */
  int reflects;              /* Uses the reflection of libGDX. */
  int reads_json;            /* Names the class Json. */
  int binds;                 /* Names a package of a bound library. */
  int big_longs;             /* Needs all 64 bits of a long. */
  int opens;                 /* Calls a method that opens the address of a URL. */
  int dates;                 /* Names a class of the JDK that gives or takes a Date. */
  int sets_streams;          /* Calls System.setOut or System.setErr. */
  int shows_frames;          /* Asks an error for its stack trace. */
} JavaFile;

/* The names that the files of runtime/ export, see shared_names.h. */
typedef struct SharedName {
  struct SharedName *next;
  const char *name;
  unsigned file;
} SharedName;

enum { SHARED_BUCKETS = 512 };

typedef struct {
  int known;
  SharedName *names[SHARED_BUCKETS];
} SharedNames;

/* What the Java files of one compilation have in common. */
typedef struct {
  JavaFile *files;
  SharedNames shared;
} JavaState;

static JavaState *java_state(Java *j) {
  return language_state(j->frontend, &java_language, sizeof(JavaState));
}

/* The groups of a program, found when the first of its files is read. */
static JavaFile **program_files(Java *j) {
  return &java_state(j)->files;
}

static JavaFile *known_file(Java *j, const char *file) {
  JavaFile *known = *program_files(j);
  while (known && strcmp(known->file, file)) {
    known = known->next;
  }
  return known;
}

/* Whether this file or one that leads to it names a package of a bound library. */
static int program_binds(Java *j) {
  for (JavaFile *file = *program_files(j); file; file = file->next) {
    if (file->binds) {
      return 1;
    }
  }
  return binds_library(j);
}

/* Whether the file of UNIT names a class of the JDK that gives or takes a Date. */
static int names_calendar(Java *unit) {
  static const char *const names[] = {"Calendar",      "GregorianCalendar", "TimeZone",
                                      "DateFormat",    "SimpleDateFormat",  "Instant",
                                      "MessageFormat", "FileTime",          "sql"};
  Lexer look = {.source = unit->l.source, .rules = &java_lexer_rules};
  for (lex_next(&look); look.token.kind != TOK_END; lex_next(&look)) {
    for (size_t i = 0; look.token.kind == TOK_NAME && i < sizeof names / sizeof *names;
         i++) {
      if (token_is(&look, names[i])) {
        return 1;
      }
    }
  }
  return 0;
}

/* Whether the program has the Date of the JDK, which its calendars and formats know,
 * and not the smaller one of library/. */
static int jdk_dates(Java *j) {
  for (JavaFile *file = *program_files(j); file; file = file->next) {
    if (file->dates) {
      return 1;
    }
  }
  return names_calendar(j);
}

/* Whether FILE belongs to the Java library itself. */
static int library_source(Java *j, const char *file) {
  const char *own = library_folder(j);
  return own && !strncmp(file, own, strlen(own));
}

static void add_file(Java *j, Name **files, const char *file, const char *from) {
  if (file && strcmp(file, from) && !lookup(*files, file)) {
    declare(j, files, file, NULL, 0);
  }
}

/* The file of a class that the text names with its package, such as shop.parts.Wheel.
 * The JDK has its own way for a full name. */
static const char *written_file(Java *j) {
  const char *start = j->l.token.text;
  Lexer look = j->l;
  if (*start < 'a' || *start > 'z' || !strcmp(start, "java")) {
    return NULL;
  }
  int upper = 0;
  const char *name = start;
  for (lex_next(&look); !upper && token_take(&look, ".") &&
                        look.token.kind == TOK_NAME && strlen(name) < 400;
       lex_next(&look)) {
    name = format(j, "%s.%s", name, look.token.text);
    upper = *look.token.text >= 'A' && *look.token.text <= 'Z';
  }
  return upper ? source_import(j, name, j->l.token.start) : NULL;
}

/* The other files whose classes a file names. */
static Name *used_files(Java *j, const char *file, JavaFile *asks) {
  Java *unit = file_header(j, file);
  Name *files = NULL, *seen = NULL;
  asks->binds = binds_library(unit);
  asks->dates = names_calendar(unit) && !library_source(j, file);
  asks->big_longs = needs_big_longs(j, unit->l.source, library_source(j, file));
  for (Name *class = unit->declared_types; class; class = class->next) {
    add_file(j, &files, class->type ? class_file(unit, class->name) : NULL, file);
  }
  for (Name *nested = unit->nested_imports; nested; nested = nested->next) {
    add_file(j, &files, nested->container, file);
  }
  for (int selector = 0; unit->l.token.kind != TOK_END;) {
    const char *name = unit->l.token.text;
    if (unit->l.token.kind == TOK_NAME && !selector && *name >= 'A' && *name <= 'Z' &&
        !lookup(seen, name)) {
      declare(j, &seen, name, NULL, 0);
      add_file(j, &files, class_file(unit, name), file);
    }
    if (unit->l.token.kind == TOK_NAME && !selector && after(unit, ".")) {
      add_file(j, &files, written_file(unit), file);
    }
    if (token_is(&unit->l, "getClass")) {
      Lexer look = unit->l;
      lex_next(&look);
      asks->names_classes |= token_take(&look, "(") && token_take(&look, ")") &&
                             token_take(&look, ".") && token_is(&look, "getName");
    }
    asks->asks_classes |=
        token_is(&unit->l, "getClass") ||
        (selector && (token_is(&unit->l, "class") || token_is(&unit->l, "forName")));
    asks->reflects |= token_is(&unit->l, "ClassReflection");
    asks->reads_json |= token_is(&unit->l, "Json");
    asks->opens |= selector && (token_is(&unit->l, "openConnection") ||
                                token_is(&unit->l, "openStream"));
    asks->shows_frames |= selector && (token_is(&unit->l, "printStackTrace") ||
                                       token_is(&unit->l, "getStackTrace"));
    asks->sets_streams |=
        selector && (token_is(&unit->l, "setOut") || token_is(&unit->l, "setErr"));
    if (token_is(&unit->l, "instanceof")) {
      Lexer look = unit->l;
      lex_next(&look);
      asks->tests_functions |= tested_function(unit, look.token.text) != NULL;
      look = unit->l;
      do {
        lex_next(&look);
      } while (look.token.kind == TOK_NAME || token_is(&look, "."));
      asks->tests_arrays |= token_is(&look, "[");
    }
    selector = token_is(&unit->l, ".");
    lex_next(&unit->l);
  }
  return files;
}

/* Put the files with base classes and values of static fields first. */
static void place_file(Java *j, JavaFile *file, JavaFile ***last) {
  if (file->placed) {
    return;
  }
  file->placed = 1;
  Java *unit = source_file(j, file->file);
  Name *needs = NULL;
  for (Name *class = unit->units; class; class = class->next) {
    if (class->base) {
      const char *base = piece(j, class->base, strcspn(class->base, "<$"));
      add_file(j, &needs, class_file(unit, base), file->file);
    }
    for (Name *name = class->static_names; name; name = name->next) {
      add_file(j, &needs, class_file(unit, name->name), file->file);
    }
  }
  for (Name *need = needs; need; need = need->next) {
    JavaFile *other = known_file(j, need->name);
    if (other && other->leader == file->leader) {
      place_file(j, other, last);
    }
  }
  **last = file;
  *last = &file->member;
}

static void close_group(Java *j, JavaFile *node, JavaFile **stack) {
  JavaFile *sorted = NULL, *file;
  unsigned size = 0;
  do {
    file = *stack;
    *stack = file->member;
    file->stacked = 0;
    size++;
    JavaFile **at = &sorted;
    while (*at && strcmp((*at)->file, file->file) < 0) {
      at = &(*at)->member;
    }
    file->member = *at;
    *at = file;
  } while (file != node);
  if (size == 1) {
    return;
  }
  JavaFile **files = source_alloc(j->l.source->arena, size * sizeof *files);
  unsigned n = 0;
  for (file = sorted; file; file = file->member) {
    files[n++] = file;
  }
  JavaFile *leader = files[0], **last = &leader->first;
  for (unsigned i = 0; i < size; i++) {
    files[i]->leader = leader;
    files[i]->size = size;
    files[i]->member = NULL;
  }
  for (unsigned i = 0; i < size; i++) {
    place_file(j, files[i], &last);
  }
}

static JavaFile *visit_file(Java *j, const char *file, JavaFile **stack,
                            unsigned *count) {
  Arena *arena = &j->frontend->arena;
  JavaFile *node = source_alloc(arena, sizeof *node);
  ++*count;
  *node = (JavaFile){.next = *program_files(j),
                     .leader = node,
                     .member = *stack,
                     .file = source_text(arena, file, strlen(file)),
                     .index = *count,
                     .low = *count,
                     .size = 1,
                     .stacked = 1};
  *program_files(j) = *stack = node;
  for (Name *use = used_files(j, file, node); use; use = use->next) {
    JavaFile *other = known_file(j, use->name);
    if (!other) {
      other = visit_file(j, use->name, stack, count);
      node->low = other->low < node->low ? other->low : node->low;
    } else if (other->stacked) {
      node->low = other->index < node->low ? other->index : node->low;
    }
  }
  node->library = j->libraries->classes != NULL;
  if (node->low == node->index) {
    close_group(j, node, stack);
  }
  return node;
}

static JavaFile *java_file(Java *j, const char *file) {
  JavaFile *known = known_file(j, file), *stack = NULL;
  unsigned count = 0;
  HostFileInfo status;
  if (known || host_stat(file, 1, &status) || status.kind != HOST_FILE) {
    return known;
  }
  return visit_file(j, file, &stack, &count);
}

/* Whether a file of the program asks for classes: 2 if it uses a bound library also.
 * The classes of the Java library itself stay as they are, and it asks only for the
 * names of the classes that extend its own. */
static int java_program(Java *j, const char *file) {
  int asks = 0, library = 0;
  const char *own = library_folder(j);
  if (!file || !own || !known_file(j, file) || !strncmp(file, own, strlen(own))) {
    return 0;
  }
  for (JavaFile *known = *program_files(j); known; known = known->next) {
    asks |= strncmp(known->file, own, strlen(own)) ? known->asks_classes
                                                   : known->names_classes;
    library |= known->library;
  }
  return asks ? 1 + library : 0;
}

/* Whether some file of the program asks for which interface of the JDK a lambda is. */
static int tests_functions(Java *j) {
  for (JavaFile *known = *program_files(j); known; known = known->next) {
    if (known->tests_functions) {
      return 1;
    }
  }
  return 0;
}

/* Whether some file of the program asks what kind of array a value is. */
static int tests_arrays(Java *j) {
  for (JavaFile *known = *program_files(j); known; known = known->next) {
    if (known->tests_arrays) {
      return 1;
    }
  }
  return 0;
}

/* Whether some file of the program needs all 64 bits of a long. */
static int program_needs_big_longs(Java *j) {
  const JavaFile *known = *program_files(j);
  if (!known) {
    return needs_big_longs(j, j->l.source, 0);
  }
  while (known && !known->big_longs) {
    known = known->next;
  }
  return known != NULL;
}

/* Whether what the program prints can go to another stream than the console. */
static int sets_streams(Java *j) {
  for (JavaFile *known = *program_files(j); known; known = known->next) {
    if (known->sets_streams) {
      return 1;
    }
  }
  return 0;
}

/* Whether this file belongs to a program that shows stack traces, and not to library/.
 */
static int shows_frames(Java *j) {
  if (strstr(j->original->path, "library/java/")) {
    return 0;
  }
  for (JavaFile *known = *program_files(j); known; known = known->next) {
    if (known->shows_frames && !strstr(known->file, "library/java/")) {
      return 1;
    }
  }
  return 0;
}

/* Whether some file of the program opens the address of a URL. */
static int opens_addresses(Java *j) {
  for (JavaFile *known = *program_files(j); known; known = known->next) {
    if (known->opens) {
      return 1;
    }
  }
  return 0;
}

/* Whether some file of the program asks libGDX about the members of classes. */
static int reflects(Java *j) {
  for (JavaFile *known = *program_files(j); known; known = known->next) {
    if (known->reflects) {
      return 1;
    }
  }
  return 0;
}

/* Whether the program lets libGDX write and read objects as text. */
static int keeps_json(Java *j) {
  int json = 0, library = 0;
  for (JavaFile *known = *program_files(j); known; known = known->next) {
    json |= known->reads_json;
    library |= known->library;
  }
  return json && library;
}

static int same_group(Java *j, const char *file) {
  JavaFile *known = j->group ? known_file(j, file) : NULL;
  return known && known->leader == j->group;
}

static void write_import(Java *j, const char *simple, const char *target, int runtime);

/* An import of any file in a group is one of its module, and one import is enough
 * for all files of a group. */
static void emit_import(Java *j, const char *simple, const char *target, int runtime) {
  size_t length = strlen(target);
  if (j->normalized && length > 5 && !strcmp(target + length - 5, ".java")) {
    JavaFile *file = java_file(j, target);
    if (same_group(j, target)) {
      return;
    }
    target = file ? file->leader->file : target;
  }
  if (!j->group || !j->normalized) {
    write_import(j, simple, target, runtime);
    return;
  }
  const char *alias = strstr(simple, " as "), *local = alias ? alias + 4 : simple;
  Name *known = lookup(j->group_imports, local);
  if (known && (strcmp(known->type, target) || strcmp(known->base, simple))) {
    error(j, format(j, "files that refer to each other import two classes named %s",
                    local));
  }
  if (!known) {
    declare(j, &j->group_imports, local, target, 0);
    known = j->group_imports;
    known->base = simple;
  }
  known->used |= runtime;
}

/* Forget the names of the last file, but keep the text and the helpers it needs. */
static void start_file(Java *j, Source *original) {
  Source *input = source_alloc(j->l.source->arena, sizeof *input);
  *input = *original;
  input->arena = j->l.source->arena;
  j->l = (Lexer){.source = input, .rules = &java_lexer_rules};
  j->original = original;
  j->spelled = source_alloc(input->arena, sizeof *j->spelled);
  *j->spelled = (Spellings){0};
  j->package = j->owner = j->entry = j->view = j->result = j->expected = NULL;
  j->members = j->locals = j->declared_types = j->type_parameters = NULL;
  j->local_names = j->bound_types = j->units = j->own_names = j->last_class =
      j->chosen = NULL;
  j->imports = j->static_imports = j->patterns = j->qualified = NULL;
  j->bound_imports = j->nested_imports = NULL;
  j->descriptor = j->annotations = j->import_aliases = NULL;
  j->references = NULL;
  j->late_fields = NULL;
  j->module = j->modules = NULL;
  j->escapes = NULL;
  j->source_marks = NULL;
  j->escape_count = j->consumed = 0;
  j->library_sources = 0;
  j->last = (Token){0};
}

static void gather(Java *j, Name **all, const Name *names) {
  for (; names; names = names->next) {
    declare(j, all, names->name, names->type, names->is_static);
    Name copy = *names, *to = *all;
    copy.next = to->next;
    copy.index = to->index;
    copy.unindexed = to->unindexed;
    *to = copy;
  }
}

static int has_entry(Java *unit, const char *method, const char **owner) {
  for (Name *class = unit->units; class; class = class->next) {
    Name *found = lookup(class->members, method);
    if (found && found->is_method && found->is_static) {
      *owner = class->name;
      return 1;
    }
  }
  return 0;
}

static void java_translate(Java *j);

/* Compile a group into the module of its first file. */
static void compile_group(Java *j, Arena *parent) {
  Name *units = NULL, *types = NULL, *entries = NULL;
  const char *entry = NULL, *view = NULL;
  Source *own = j->original;
  for (JavaFile *file = j->group->first; file; file = file->member) {
    Source *original = own;
    if (file != j->group) {
      original = source_alloc(parent, sizeof *original);
      *original = (Source){.path = file->file, .arena = parent};
      original->text = frontend_read_source(j->frontend, file->file, &original->length);
    }
    start_file(j, original);
    java_translate(j);
    describe_classes(j);
    package_imports(j);
    library_imports(j);
    for (Name *class = j->units; class; class = class->next) {
      if (lookup(units, class->name)) {
        error(j,
              format(j, "files that refer to each other declare two classes named %s",
                     class->name));
      }
    }
    gather(j, &units, j->units);
    gather(j, &types, j->declared_types);
    if (file == j->group) {
      entry = j->entry;
      view = j->view;
    } else if (j->entry) {
      declare(j, &entries, j->entry, "main", 0);
    } else if (j->view) {
      declare(j, &entries, j->view, "zx_view", 0);
    }
  }
  for (; entries; entries = entries->next) {
    int starts = !strcmp(entries->type, "main");
    write_word(j, format(j, "export function $%s$%s() { %s }", entries->type,
                         entries->name,
                         starts ? run_main(j, entries->name)
                                : format(j, "return %s.zx_view();", entries->name)));
  }
  j->units = units;
  j->declared_types = types;
  j->entry = entry;
  j->view = view;
  for (Name *import = j->group_imports; import; import = import->next) {
    write_import(j, import->base, import->type, import->used);
  }
}

/* The module of any other file of a group. */
static void pass_on(Java *j, JavaFile *file) {
  const char *const methods[] = {"main", "zx_view"};
  const char *leader = file->leader->file, *owner;
  write_word(j, format(j, "export * from \"%s\";", leader));
  for (int i = 0; i < 2; i++) {
    if (has_entry(source_file(j, file->file), methods[i], &owner)) {
      const char *name = format(j, "$%s$%s", methods[i], owner);
      write_import(j, name, leader, 1);
      write_word(j,
                 format(j, "export function %s() { return %s(); }", methods[i], name));
    }
  }
}
