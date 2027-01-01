/* ---- Boxed numbers ----
 * An Integer, Float, Boolean and so on is the plain value or null. Its class is known
 * from the source, so only a value of type Number or Object loses it. */

static const char *const box_names[][2] = {
    {"Integer", "int"},    {"Float", "float"},    {"Long", "long"},
    {"Double", "double"},  {"Short", "short"},    {"Byte", "byte"},
    {"Character", "char"}, {"Boolean", "boolean"}};

static const char box_support[] =
    "type $Integer=number|null;type $Float=number|null;"
    "type $Double=number|null;type $Short=number|null;type $Byte=number|null;"
    "type $Character=number|null;type $Boolean=boolean|null;"
    "function $null():never{throw new Error('NullPointerException');}"
    "function $boxSame(a:any,b:any):boolean{"
    "return a===b?a!==0||1/a===1/b:a!==a&&b!==b;} ";

/* The primitive type of a boxed type, or nothing for any other type. */
static const char *unboxed_kind(Java *j, const char *kind) {
  for (size_t i = 0; i < sizeof box_names / sizeof *box_names; i++) {
    if (!strcmp(kind, box_names[i][0])) {
      return lookup(j->declared_types, kind) ? NULL : box_names[i][1];
    }
  }
  return NULL;
}

/* The object that Integer.valueOf() and new Integer() give. */
static const char *box_object(Java *j, const char *kind) {
  static const char start[] = "$PrimitiveBox<";
  size_t n = sizeof start - 1;
  return strncmp(kind, start, n)
             ? NULL
             : format(j, "%.*s", (int)strlen(kind + n) - 1, kind + n);
}

/* Boolean.TRUE and Boolean.FALSE are written as literals, which are never null. */
static int boolean_text(Java *j, size_t start) {
  const char *text = j->buffer + start;
  size_t n = j->length - start;
  while (n && (*text == ' ' || *text == '(')) {
    text++;
    n--;
  }
  size_t word = n >= 4 && !memcmp(text, "true", 4)    ? 4
                : n >= 5 && !memcmp(text, "false", 5) ? 5
                                                      : 0;
  return word && (n == word || text[word] == ' ' || text[word] == ')');
}

/* Takes the value out of the box written since START. Returns its primitive type. */
static const char *unbox(Java *j, size_t start, const char *kind) {
  const char *object = box_object(j, kind);
  if (object) {
    wrap(j, start, "(", ").v");
    return unboxed_kind(j, object);
  }
  const char *plain = unboxed_kind(j, kind);
  if (plain && !boolean_text(j, start)) {
    j->boxes |= 1;
    wrap(j, start, "((", ") ?? $null())");
  }
  return plain;
}

/* The same for a value that ends at END, before more text. Returns what it added. */
static size_t unbox_part(Java *j, size_t start, size_t end, const char *kind) {
  int object = box_object(j, kind) != NULL;
  const char *before = object ? "(" : "((", *after = object ? ").v" : ") ?? $null())";
  j->boxes |= !object;
  wrap(j, end, after, "");
  wrap(j, start, before, "");
  return strlen(before) + strlen(after);
}

static int holds_box(Java *j, const char *kind) {
  return box_object(j, kind) || unboxed_kind(j, kind);
}

static const char *boxed(const char *kind) {
  for (size_t i = 0; i < sizeof box_names / sizeof *box_names; i++) {
    if (!strcmp(kind, box_names[i][1])) {
      return box_names[i][0];
    }
  }
  return kind;
}

/* The box that a value of type FROM needs as a TARGET of type Number, or nothing. */
static const char *number_box(Java *j, const char *target, const char *from) {
  const char *box = unboxed_kind(j, from) ? from : boxed(from);
  return !strcmp(target, "Number") && !lookup(j->declared_types, target) &&
                 unboxed_kind(j, box)
             ? box
             : NULL;
}

static int plain_kind(const char *kind) {
  return boxed(kind) != kind;
}

/* The Java name of a type argument that the generated text has in its own form. */
static const char *java_argument(Java *j, const char *actual) {
  return !strcmp(actual, "string")                       ? "String"
         : *actual == '$' && unboxed_kind(j, actual + 1) ? actual + 1
                                                         : actual;
}

static const char *operation(Java *j, int minimum);
static int number_text(Java *j, size_t start, const char *kind);
static void convert(Java *j, size_t start, const char *target, const char *from);

/* A method of the boxed value written since START, whose name has been read. */
static const char *boxed_member(Java *j, size_t start, const char *kind,
                                const char *name) {
  const char *object = box_object(j, kind), *receiver = kind;
  kind = object ? object : kind;
  const char *plain = unboxed_kind(j, kind);
  static const char *const values[][2] = {
      {"intValue", "int"},       {"floatValue", "float"},    {"longValue", "long"},
      {"doubleValue", "double"}, {"shortValue", "short"},    {"byteValue", "byte"},
      {"charValue", "char"},     {"booleanValue", "boolean"}};
  static const char *const others[] = {"equals",   "compareTo", "hashCode",
                                       "toString", "isNaN",     "isInfinite"};
  int value = 8, other = 6, real;
  if (!plain || !token_is(&j->l, "(")) {
    return NULL;
  }
  while (value && strcmp(values[value - 1][0], name)) {
    value--;
  }
  while (other && strcmp(others[other - 1], name)) {
    other--;
  }
  if (!value && !other) {
    return NULL;
  }
  next(j);
  unbox(j, start, receiver);
  real = !strcmp(plain, "float") || !strcmp(plain, "double");
  if (value) {
    const char *target = values[value - 1][1];
    expect(j, ")");
    if (real && !strcmp(target, "long")) {
      j->longs |= big_longs(j);
      wrap(j, start, big_longs(j) ? "$toLong(" : "Math.trunc(", ")");
    } else if ((strcmp(target, "double") && strcmp(target, "long")) ||
               (!strcmp(target, "double") && !strcmp(plain, "long") && big_longs(j))) {
      convert(j, start, target, plain);
    }
    return target;
  }
  if (other > 2) {
    expect(j, ")");
  }
  j->wrappers = j->builders = j->math_calls = 1;
  j->numeric |= 3;
  if (other <= 2) {
    write_word(j, ",");
    size_t at = j->length;
    const char *given = operation(j, 2), *type = unboxed_kind(j, given);
    if (box_object(j, given)) {
      type = unbox(j, at, given);
    } else if (other == 2) {
      unbox(j, at, given);
    }
    type = type ? type : plain_kind(given) ? given : plain;
    expect(j, ")");
    if (strcmp(type, plain)) {
      wrap(j, at, "(", ", undefined)"); /* Boxes of two classes are never equal. */
    }
    wrap(j, start, other == 1 ? "$boxSame(" : format(j, "$boxCompare('%s',", kind),
         ")");
    return other == 1 ? "boolean" : "int";
  }
  if (other == 3) {
    wrap(j, start, format(j, "$boxHash('%s',", kind), ")");
    return "int";
  }
  if (other == 4) {
    if (!number_text(j, start, plain)) {
      wrap(j, start, "String(", ")");
    }
    return "String";
  }
  wrap(j, start, other == 5 ? "Number.isNaN(" : "(Math.abs(",
       other == 5 ? ")" : ") === Infinity)");
  return "boolean";
}
