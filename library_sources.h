/* ---- Classes of the JDK that come as Java source ---- */

/* The folder library/ holds classes of java.util as Java source, which a program
 * compiles like its own files. Another implementation in this frontend covers far
 * more of java.util, for strings only and with types of the JDK around it. A file
 * that needs that one keeps it for all of its collections. */

/* The folder as the files in it name it, also when a link leads to the SDK. */
static const char *library_folder(Java *j) {
  const char *root = j->frontend->compiler_root;
  if (!j->library_folder && root) {
    const char *folder = format(j, "%s/src/compiler/frontends/java/library", root);
    char *real = host_realpath(folder);
    j->library_folder = format(j, "%s/", real ? real : folder);
    free(real);
  }
  return j->library_folder;
}

static const char *library_path(Java *j, const char *path) {
  const char *folder = library_folder(j);
  const char *file = folder ? format(j, "%s%s.java", folder, path) : NULL;
  HostFileInfo status;
  return file && !host_stat(file, 1, &status) && status.kind == HOST_FILE ? file : NULL;
}

static int binds_library(Java *j) {
  library_class(j, "java.");
  return j->libraries->classes != NULL;
}

/* The class of libGDX that gives this source values of any class, if it names one. Such
 * a number gets its class from the program. */
static const Name *library_reads_any(Java *j) {
  static const char *const names[] = {
      "com.badlogic.gdx.utils.reflect.ClassReflection",
      "com.badlogic.gdx.utils.reflect.Field",
      "com.badlogic.gdx.utils.reflect.Method",
      "com.badlogic.gdx.utils.Json",
  };
  for (const Name *s = j->spelled->classes; s; s = s->next) {
    const Name *class = s->library;
    for (size_t i = 0; class && class->type && i < sizeof names / sizeof *names; i++) {
      if (!strcmp(class->name, names[i])) {
        return class;
      }
    }
  }
  return NULL;
}

/* Whether NAME is in a package that always comes from library/. */
static int shipped_package(const char *name) {
  static const char *const packages[] = {"java.util.Format",
                                         "java.util.IllegalFormat",
                                         "java.util.UnknownFormat",
                                         "java.util.MissingFormat",
                                         "java.util.DuplicateFormat",
                                         "java.util.InvalidPropertiesFormat",
                                         "java.util.MissingResource",
                                         "java.util.IllformedLocale",
                                         "java.math.",
                                         "java.io.",
                                         "java.nio.",
                                         "java.util.zip.",
                                         "java.util.jar.",
                                         "java.security.",
                                         "java.lang.ref."};
  for (size_t i = 0; i < sizeof packages / sizeof *packages; i++) {
    if (!strncmp(name, packages[i], strlen(packages[i]))) {
      return 1;
    }
  }
  return 0;
}

/* Whether the source has the listeners of the window toolkit, which are of any type. */
static int awt_listeners(Java *j) {
  const char *text = j->l.source->text;
  return strstr(text, "java.awt.") || strstr(text, "javax.swing.");
}

/* The file of a class of java.util or a package in it, or of one of the packages above;
 * nested classes have none. */
static const char *library_file(Java *j, const char *name) {
  if (!strncmp(name, "java.nio.", 9) && library_class(j, name)) {
    return NULL; /* The buffers of a library that the program uses. */
  }
  if ((!shipped_package(name) && strncmp(name, "java.util.", 10)) ||
      (!strcmp(name, "java.util.Date") && jdk_dates(j)) ||
      (!strcmp(name, "java.util.EventListener") && awt_listeners(j))) {
    return NULL;
  }
  char *path = source_text(j->l.source->arena, name, strlen(name));
  for (char *part = path, *dot; (dot = strchr(part, '.')); part = dot + 1) {
    if (*part >= 'A' && *part <= 'Z') {
      return NULL;
    }
    *dot = '/';
  }
  return library_path(j, path);
}

static const char *collection_type(const char *owner);

/* Whether a library that this source uses makes NAME, a class or a whole package. */
static int made_by_library(Java *j, const char *name) {
  size_t length = strlen(name);
  if (strncmp(name, "java.", 5) || library_class(j, name)) {
    return !strncmp(name, "java.", 5);
  }
  for (Name *class = j->libraries->classes;
       class && length > 2 && !strcmp(name + length - 2, ".*"); class = class->next) {
    if (!strncmp(class->name, name, length - 1)) {
      return 1;
    }
  }
  return 0;
}

static int needs_jdk_types(Java *j, const char *name) {
  if (library_file(j, name) || !strcmp(name, "java.util.concurrent.atomic.*") ||
      !strcmp(name, "java.util.stream.*")) {
    return 0;
  }
  if (!strncmp(name, "java.util.", 10) &&
      (!strchr(name + 10, '.') || !strncmp(name + 10, "function.", 9) ||
       !strncmp(name + 10, "concurrent.", 11))) {
    size_t length = strlen(name);
    return (collection_type(name) ||
            (length > 5 && (!strcmp(name + length - 5, "Queue") ||
                            !strcmp(name + length - 5, "Deque")))) &&
           !library_file(j, name);
  }
  /* These packages take and give collections of the JDK. */
  static const char *const other[] = {"java.beans.", "javax.management.",
                                      "javax.sound.midi.", "com.sun.", "jdk."};
  for (size_t i = 0; i < sizeof other / sizeof *other; i++) {
    if (!strncmp(name, other[i], strlen(other[i]))) {
      return !made_by_library(j, name);
    }
  }
  return !strncmp(name, "android.", 8) && !made_by_library(j, name);
}

/* Whether the collections of this file come from library/. */
static int uses_library(Java *j) {
  if (j->library_sources) {
    return j->library_sources == 1;
  }
  j->library_sources = 1;
  Lexer look = {.source = j->l.source, .rules = &java_lexer_rules};
  lex_next(&look);
  while (look.token.kind != TOK_END) {
    int imported = token_is(&look, "import"), member = token_is(&look, ".");
    lex_next(&look);
    if (imported) {
      token_take(&look, "static");
      const char *name = "";
      while (look.token.kind != TOK_END && !token_is(&look, ";")) {
        name = format(j, "%s%s", name,
                      token_is(&look, ".")   ? "."
                      : token_is(&look, "*") ? "*"
                                             : look.token.text);
        lex_next(&look);
      }
      if (needs_jdk_types(j, name)) {
        j->library_sources = 2;
      }
    } else if (!member && (token_is(&look, "java") || token_is(&look, "javax"))) {
      /* A class of the JDK that is written with its package. */
      const char *name = look.token.text;
      Lexer part = look;
      lex_next(&part);
      while (token_take(&part, ".") && part.token.kind == TOK_NAME) {
        name = format(j, "%s.%s", name, part.token.text);
        if (*part.token.text >= 'A' && *part.token.text <= 'Z') {
          j->library_sources = needs_jdk_types(j, name) ? 2 : j->library_sources;
          break;
        }
        lex_next(&part);
      }
    }
  }
  return j->library_sources == 1;
}

/* Whether the class comes from library/ also in a file with the collections of the
 * JDK, because it is no collection. */
static int always_shipped(const char *name) {
  static const char *const kinds[] = {"Queue", "Deque", "Map", "Set", "List"};
  if (shipped_package(name)) {
    return 1;
  }
  const char *simple = strrchr(name, '.') + 1;
  size_t length = strlen(simple);
  for (size_t i = 0; i < sizeof kinds / sizeof *kinds; i++) {
    size_t n = strlen(kinds[i]);
    if (length >= n && !strcmp(simple + length - n, kinds[i])) {
      return 0;
    }
  }
  return !strncmp(name, "java.util.concurrent.", 21) &&
         strncmp(name + 21, "atomic.", 7);
}

/* The name of an imported class. A "$" marks one that library/ declares. */
static const char *shipped_class(Java *j, const char *name) {
  int shipped = library_file(j, name) && (always_shipped(name) || uses_library(j));
  return shipped ? format(j, "$%s", name) : name;
}

/* The source of a class of java.lang, which no import names. */
static const char *language_class(Java *j, const char *simple) {
  int shipped = !strcmp(simple, "Enum") || !strcmp(simple, "Thread") ||
                !strcmp(simple, "ThreadLocal") || !strcmp(simple, "Runtime") ||
                !strcmp(simple, "AutoCloseable") || !strcmp(simple, "Cloneable") ||
                !strcmp(simple, "StackTraceElement") ||
                (!strcmp(simple, "Iterable") && uses_library(j));
  return shipped ? library_path(j, format(j, "java/lang/%s", simple)) : NULL;
}
