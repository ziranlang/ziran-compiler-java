/* ---- The files of runtime/ ----
 * All modules of a program share them, so that they agree on the classes in them. A
 * name that the text of a module uses and one of these files exports comes from there.
 */

static const char *const shared_files[] = {
    "frontends/java/boxes",
    "frontends/java/runtime/arrays",
    "frontends/java/runtime/characters",
    "frontends/java/runtime/comparators",
    "frontends/java/runtime/functions",
    "frontends/java/runtime/libraries",
    "frontends/java/runtime/locales",
    "frontends/java/runtime/math",
    "frontends/java/runtime/objects",
    "frontends/java/runtime/scanner",
    "frontends/java/runtime/streams",
    "frontends/java/runtime/throwables",
    "shared/jvm/builders",
    "shared/jvm/network",
    "shared/jvm/pipelines",
    "shared/jvm/text",
};

static SharedName **shared_place(SharedNames *names, const char *name, size_t length) {
  uint32_t hash = 2166136261u;
  for (size_t i = 0; i < length; i++) {
    hash = (hash ^ (unsigned char)name[i]) * 16777619u;
  }
  SharedName **at = &names->names[hash % SHARED_BUCKETS];
  while (*at && (strncmp((*at)->name, name, length) || (*at)->name[length])) {
    at = &(*at)->next;
  }
  return at;
}

static const char *shared_path(Java *j, unsigned file) {
  return format(j, "%s/src/compiler/%s.ts", j->frontend->compiler_root,
                shared_files[file]);
}

/* Each declaration for export starts a line. */
static void read_shared_names(Java *j, SharedNames *names) {
  names->known = 1;
  Arena *arena = &j->frontend->arena;
  for (unsigned i = 0; i < sizeof shared_files / sizeof *shared_files; i++) {
    size_t length;
    const char *at = frontend_read_source(j->frontend, shared_path(j, i), &length);
    while ((at = strstr(at, "\nexport "))) {
      const char *name = strchr(at, '$');
      at += sizeof "\nexport " - 1;
      size_t n = 0;
      while (name && name_character(name[n])) {
        n++;
      }
      SharedName **place = n ? shared_place(names, name, n) : NULL;
      if (place && !*place) {
        *place = source_alloc(arena, sizeof **place);
        **place = (SharedName){NULL, source_text(arena, name, n), i};
      }
    }
  }
}

/* Imports what the text so far uses of these files. */
static void import_shared(Java *j) {
  if (!j->frontend->compiler_root) {
    return;
  }
  JavaState *state = java_state(j);
  if (!state->shared.known) {
    read_shared_names(j, &state->shared);
  }
  const char *wanted[sizeof shared_files / sizeof *shared_files] = {NULL};
  Name *used = NULL;
  append(j, "", 1);
  j->length--;
  for (const char *at = j->buffer; (at = strchr(at, '$'));) {
    size_t n = 1;
    while (name_character(at[n])) {
      n++;
    }
    char before = at == j->buffer ? ' ' : at[-1];
    if (before != '.' && before != '\'' && before != '"' && !name_character(before)) {
      const SharedName *shared = *shared_place(&state->shared, at, n);
      if (shared && !lookup(used, shared->name)) {
        declare(j, &used, shared->name, NULL, 1);
        const char **names = &wanted[shared->file];
        *names = *names ? format(j, "%s, %s", *names, shared->name) : shared->name;
      }
    }
    at += n;
  }
  for (unsigned i = 0; i < sizeof wanted / sizeof *wanted; i++) {
    if (wanted[i]) {
      wrap(j, 0, format(j, "import { %s } from \"%s\"; ", wanted[i], shared_path(j, i)),
           "");
    }
  }
}
