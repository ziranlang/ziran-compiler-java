/* ---- The methods of a file, for java.lang.ErrorTrace ----
 * A program that asks for stack traces gets a table of the lines of each method. */

static int line_at(Java *j, size_t offset) {
  const char *text = j->original->text;
  int line = 1;
  for (const char *at = text; (at = memchr(at, '\n', text + offset - at)); at++) {
    line++;
  }
  return line;
}

/* The method or lambda NAME of this class, from START to the last token. */
static void record_frame(Java *j, size_t start, const char *name) {
  if (!j->normalized || !j->descriptor || !shows_frames(j)) {
    return;
  }
  const char *path = j->original->path, *slash = strrchr(path, '/');
  path = slash ? slash + 1 : path;
  size_t end = j->l.token.start;
  while (end > start + 1 && strchr(" \t\r\n", j->l.source->text[end - 1])) {
    end--;
  }
  if (!j->frames || strcmp(j->frames->type, path)) {
    declare(j, &j->frames, format(j, "%s;", path), path, 0);
  }
  declare(j, &j->frames,
          format(j, "%s %s %d %d;", binary_name(j, j->descriptor->name), name,
                 line_at(j, start), line_at(j, end - 1)),
          path, 0);
}

static void emit_frames(Java *j) {
  size_t length = 0;
  for (Name *row = j->frames; row; row = row->next) {
    length += strlen(row->name);
  }
  if (length) {
    char *rows = source_alloc(j->l.source->arena, length + 1), *at = rows + length;
    *at = 0;
    for (Name *row = j->frames; row; row = row->next) {
      at -= strlen(row->name);
      memcpy(at, row->name, strlen(row->name));
    }
    /* The folders of the package tell files of the same name apart. */
    const char *path = j->group ? j->group->file : j->original->path;
    const char *key = path + strlen(path);
    for (int parts = 0; key > path && (parts += key[-1] == '/') < 4; key--) {
    }
    wrap(j, 0, format(j, "$ErrorTrace.add('%s', '%s'); ", key, rows), "");
  }
  if (length || j->shows_frames) {
    language_import(j, "java/lang/ErrorTrace", "$ErrorTrace");
  }
}
