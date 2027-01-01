/* A builder has one method for all forms of append, and a class in library/ or of the
 * program one for each. */
static const char append_support[] =
    "const $append=(t:any,v:any,i?:number,k?:number):any=>t.append?i===undefined?"
    "t.append(typeof "
    "v==='number'?String.fromCharCode(v):v):t.append(v,i,k):i!==undefined?t.append$$"
    "arity3(v,i,k):"
    "typeof v==='number'?t.append$$char(v):t.append$$CharSequence(v); ";

/* Java overload selection precedes numeric lowering. A char and an int
 * otherwise arrive at the same generated method as a number. */
static const char *builder_method(Java *j, const char *kind, const char *name) {
  int loose = !strcmp(kind, "Appendable") || !strcmp(kind, "java.lang.Appendable");
  j->appends |= loose;
  write_word(j, loose ? "," : format(j, ".%s(", name));
  expect(j, "(");
  int index = 0;
  if (!token_is(&j->l, ")")) {
    do {
      if (index) {
        write_word(j, ",");
      }
      size_t start = j->length;
      const char *arg = operation(j, 2);
      if ((!strcmp(name, "append") && !index && !loose) ||
          (!strcmp(name, "insert") && index == 1)) {
        number_text(j, start, arg);
      }
      index++;
    } while (take(j, ","));
  }
  expect(j, ")");
  write_word(j, ")");
  if (!strcmp(name, "charAt")) {
    return "char";
  }
  if (!strcmp(name, "toString") || !strcmp(name, "substring")) {
    return "String";
  }
  if (!strcmp(name, "subSequence")) {
    return "CharSequence";
  }
  if (!strcmp(name, "append") || !strcmp(name, "appendCodePoint") ||
      !strcmp(name, "delete") || !strcmp(name, "deleteCharAt") ||
      !strcmp(name, "insert") || !strcmp(name, "repeat") || !strcmp(name, "replace") ||
      !strcmp(name, "reverse")) {
    return kind;
  }
  if (!strcmp(name, "setLength") || !strcmp(name, "getChars") ||
      !strcmp(name, "setCharAt") || !strcmp(name, "ensureCapacity") ||
      !strcmp(name, "trimToSize")) {
    return "void";
  }
  return "int";
}
