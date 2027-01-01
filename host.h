/* ---- The host ----
 * Classes of java.lang in library/ that programs use without naming them, and the C
 * functions behind their native methods. */

/* Imports the class NAME of java.lang as ALIAS, after all files of a group. */
static void language_import(Java *j, const char *name, const char *alias) {
  const char *path = library_path(j, format(j, "java/lang/%s", name));
  if (!path) {
    error(j, format(j, "the class %s of the Java library is missing", name));
  }
  JavaFile *file = java_file(j, path);
  write_import(j, format(j, "%s as %s", name, alias), file ? file->leader->file : path,
               1);
}

/* The name of the function java_NAME of host.c in this module. */
static const char *native_call(Java *j, const char *name) {
  if (!lookup(j->natives, name)) {
    declare(j, &j->natives, name, NULL, 0);
  }
  return format(j, "$native_%s", name);
}

/* The body of a native method, which only library/ can have. */
static const char *native_body(Java *j, const char *name) {
  const char *own = library_folder(j), *arguments = "";
  if (!own || strncmp(j->original->path, own, strlen(own))) {
    return "{ throw new Error('UnsatisfiedLinkError'); }";
  }
  for (Name *v = j->locals; v != j->descriptor->captures; v = v->next) {
    arguments = format(j, "%s%s%s", v->base ? v->base : v->name, *arguments ? "," : "",
                       arguments);
  }
  return format(j, "{ return %s(%s); }", native_call(j, name), arguments);
}

static void emit_host(Java *j) {
  if (j->system & 2) {
    language_import(j, "SystemValues", "$System");
  }
  for (Name *native = j->natives; native; native = native->next) {
    wrap(j, 0,
         format(j,
                "import { java_%s as $native_%s } from "
                "\"%s/src/compiler/frontends/java/host.c\"; ",
                native->name, native->name, j->frontend->compiler_root),
         "");
  }
}
