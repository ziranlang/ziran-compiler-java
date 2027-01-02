/* ---- String.format ----
 * The class FormatText of library/ does it, which also knows the class of each value.
 */

/* A call of METHOD of that class, whose arguments follow. */
static const char *formatter_call(Java *j, const char *method) {
  const char *type = declare_qualified(j, "java.util.FormatText", "FormatText");
  if (!type) {
    error(j, "the SDK has no java.util.FormatText");
  }
  write_word(j, format(j, "%s.", type));
  typed_call(j, type, method, NULL);
  return "String";
}

/* The call String.format, whose name has been read. */
static const char *format_call(Java *j) {
  return formatter_call(j, "$text");
}
