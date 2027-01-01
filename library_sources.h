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

/* Streams, atomic values and the collections for threads of library/ serve the programs
 * of a library, whose files pass each other collections. Another program keeps the
 * types that know all members of the JDK. */
static int inner_package(const char *name) {
  return !strncmp(name, "java.util.stream.", 17) ||
         !strncmp(name, "java.util.concurrent.", 21);
}

static int newer_class(Java *j, const char *name) {
  static const char *const names[] = {"Date",
                                      "Optional",
                                      "OptionalInt",
                                      "OptionalLong",
                                      "OptionalDouble",
                                      "EnumSet",
                                      "UUID",
                                      "IntSummaryStatistics",
                                      "LongSummaryStatistics",
                                      "DoubleSummaryStatistics"};
  if (strncmp(name, "java.util.", 10)) {
    return 0;
  }
  int newer = inner_package(name);
  for (size_t i = 0; i < sizeof names / sizeof *names; i++) {
    newer |= !strcmp(name + 10, names[i]);
  }
  return newer && !program_binds(j);
}

/* The file of a class of java.util or of a package in it; nested classes have none. */
static const char *library_file(Java *j, const char *name) {
  if (strncmp(name, "java.util.", 10) || newer_class(j, name)) {
    return NULL;
  }
  const char *path = "java/util";
  for (const char *part = name + 9; part; part = strchr(part + 1, '.')) {
    size_t length = strcspn(part + 1, ".");
    if (part[length + 1] && part[1] >= 'A' && part[1] <= 'Z') {
      return NULL;
    }
    path = format(j, "%s/%.*s", path, (int)length, part + 1);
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
  if (library_file(j, name) ||
      (program_binds(j) && (!strcmp(name, "java.util.stream.*") ||
                            !strcmp(name, "java.util.concurrent.atomic.*")))) {
    return 0;
  }
  if (!strncmp(name, "java.util.", 10) &&
      (!strchr(name + 10, '.') || !strncmp(name + 10, "function.", 9))) {
    return collection_type(name) && !library_file(j, name);
  }
  static const char *const other[] = {"java.",    "javax.",   "jdk.",    "com.sun.",
                                      "org.w3c.", "org.xml.", "android."};
  for (size_t i = 0; i < sizeof other / sizeof *other; i++) {
    if (!strncmp(name, other[i], strlen(other[i]))) {
      return strncmp(name, "java.lang.", 10) && strncmp(name, "java.io.", 8) &&
             strcmp(name, "java.nio.ByteOrder") && !made_by_library(j, name);
    }
  }
  return 0;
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
    } else if (member &&
               (token_is(&look, "spliterator") ||
                ((token_is(&look, "stream") || token_is(&look, "parallelStream")) &&
                 !program_binds(j)))) {
      Lexer call = look;
      lex_next(&call);
      if (token_is(&call, "(")) {
        j->library_sources = 2;
      }
    }
  }
  return j->library_sources == 1;
}

/* The name of an imported class. A "$" marks one that library/ declares. */
static const char *shipped_class(Java *j, const char *name) {
  return library_file(j, name) && uses_library(j) ? format(j, "$%s", name) : name;
}

/* The source of a class of java.lang, which no import names. */
static const char *language_class(Java *j, const char *simple) {
  int shipped = !strcmp(simple, "Enum") || !strcmp(simple, "Thread") ||
                (!strcmp(simple, "Iterable") && uses_library(j));
  return shipped ? library_path(j, format(j, "java/lang/%s", simple)) : NULL;
}
