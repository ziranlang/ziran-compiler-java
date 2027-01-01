/* ---- Names of JavaScript in the helpers ----
 * A program can have a class named Map, as java.util does. The helpers before the
 * program mean the one of the language. */

static int name_character(char c) {
  return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') ||
         c == '_' || c == '$';
}

static const char *find_word(const char *text, const char *name) {
  size_t length = strlen(name);
  for (const char *at = text; (at = strstr(at, name)); at += length) {
    if ((at == text || !name_character(at[-1])) && !name_character(at[length])) {
      return at;
    }
  }
  return NULL;
}

/* Whether the program declares or imports NAME. */
static int takes_name(const char *program, const char *name) {
  static const char *const before[] = {"class ", "interface ", "import { ",
                                       "import type { ", " as "};
  for (const char *at = program; (at = find_word(at, name)); at++) {
    for (size_t i = 0; i < sizeof before / sizeof *before; i++) {
      size_t n = strlen(before[i]);
      if ((size_t)(at - program) >= n && !memcmp(at - n, before[i], n)) {
        return 1;
      }
    }
  }
  return 0;
}

static void keep_global_names(Java *j, size_t helpers) {
  static const char *const names[] = {"Map", "Set", "Array", "Date"};
  for (size_t i = 0; i < sizeof names / sizeof *names; i++) {
    append(j, "", 1);
    j->length--;
    if (!find_word(j->buffer, names[i]) || !takes_name(j->buffer + helpers, names[i])) {
      continue;
    }
    for (size_t at = 0; at < helpers; at++) {
      const char *found = find_word(j->buffer + at, names[i]);
      at = found ? (size_t)(found - j->buffer) : helpers;
      if (at < helpers && (!at || !strchr(".'\"", j->buffer[at - 1]))) {
        wrap(j, at, "globalThis.", "");
        at += strlen("globalThis.");
        helpers += strlen("globalThis.");
        append(j, "", 1);
        j->length--;
      }
    }
  }
}
