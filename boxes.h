/* ---- Boxed numbers ----
 * An Integer or a Boolean is the plain value or null. The other classes of numbers are
 * objects, which java/lang/Boxes makes: a value keeps its class in a collection, in an
 * Object and in a type parameter. */

static const char *const box_names[][2] = {
    {"Integer", "int"},    {"Float", "float"},    {"Long", "long"},
    {"Double", "double"},  {"Short", "short"},    {"Byte", "byte"},
    {"Character", "char"}, {"Boolean", "boolean"}};

static const char box_support[] =
    "type $Integer=number|null;type $Boolean=boolean|null;"
    "type $Float=$PrimitiveBox|null;type $Double=$PrimitiveBox|null;"
    "type $Long=$PrimitiveBox|null;type $Short=$PrimitiveBox|null;"
    "type $Byte=$PrimitiveBox|null;type $Character=$PrimitiveBox|null;";

static const char box_imports[] =
    "$PrimitiveBox,$null,$boxNumber,$boxFloat,$boxDouble,$boxLong,$boxShort,$boxByte,"
    "$boxCharacter,$unbox,$plain,$unboxLong,$castBox,$boxIs,$asNumber,$boxCompare,$"
    "boxHash,$"
    "boxString,"
    "$wrapper,$compareWhole,$compareLong,$builderDecimal,$floatText";

/* The primitive type of a boxed type, or nothing for any other type. */
static const char *unboxed_kind(Java *j, const char *kind) {
  for (size_t i = 0; i < sizeof box_names / sizeof *box_names; i++) {
    if (!strcmp(kind, box_names[i][0])) {
      return lookup(j->declared_types, kind) ? NULL : box_names[i][1];
    }
  }
  return NULL;
}

/* Whether the values of the boxed type KIND are objects with their class. */
static int object_kind(Java *j, const char *kind) {
  return unboxed_kind(j, kind) && strcmp(kind, "Integer") && strcmp(kind, "Boolean");
}

/* The object that new Integer() and new Boolean() give. */
static const char *box_object(Java *j, const char *kind) {
  static const char start[] = "$PrimitiveBox<";
  size_t n = sizeof start - 1;
  return strncmp(kind, start, n)
             ? NULL
             : format(j, "%.*s", (int)strlen(kind + n) - 1, kind + n);
}

/* A literal is never null, such as (Integer) 5 or Boolean.TRUE. */
static int literal_value(Java *j, size_t start) {
  const char *text = j->buffer + start;
  size_t n = j->length - start;
  while (n && (*text == ' ' || *text == '(')) {
    text++;
    n--;
  }
  size_t digits = 0;
  while (digits < n && text[digits] >= '0' && text[digits] <= '9') {
    digits++;
  }
  size_t word = digits                                ? digits
                : n >= 4 && !memcmp(text, "true", 4)  ? 4
                : n >= 5 && !memcmp(text, "false", 5) ? 5
                                                      : 0;
  return word && (n == word || text[word] == ' ' || text[word] == ')');
}

/* What goes before and after a box of KIND to read its value. */
static void box_reader(Java *j, const char *kind, const char **before,
                       const char **after) {
  int object = object_kind(j, kind), made = box_object(j, kind) != NULL;
  j->boxes |= 1;
  *before = object ? (strcmp(kind, "Long") ? "$unbox(" : "$unboxLong(")
            : made ? "("
                   : "((";
  *after = object ? ")" : made ? ").v" : ") ?? $null())";
}

/* Takes the value out of the box written since START. Returns its primitive type. */
static const char *unbox(Java *j, size_t start, const char *kind) {
  const char *object = box_object(j, kind), *before, *after;
  const char *plain = unboxed_kind(j, object ? object : kind);
  if (plain && (object || object_kind(j, kind) || !literal_value(j, start))) {
    box_reader(j, kind, &before, &after);
    wrap(j, start, before, after);
  }
  return plain;
}

/* The same for a value that ends at END, before more text. Returns what it added. */
static size_t unbox_part(Java *j, size_t start, size_t end, const char *kind) {
  const char *before, *after;
  box_reader(j, kind, &before, &after);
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

/* Whether KIND is a primitive type or the class of its boxes. */
static int holds_number(Java *j, const char *kind) {
  return unboxed_kind(j, kind) || unboxed_kind(j, boxed(kind));
}

static void use_wrappers(Java *j) {
  j->wrappers = 1;
}

/* What makes a box of the class BOX from a plain value, up to the value. */
static const char *box_maker(Java *j, const char *box) {
  j->boxes |= 1;
  return format(j, "$box%s(", box);
}

/* The result of a lambda whose type only the lambda itself shows. Its address tells it
 * from Object, so it may not be a constant that shares its bytes. */
static char open_result[] = "Object";

/* Whether values of any class of numbers can have the type KIND. */
static int any_kind(Java *j, const char *kind) {
  if (kind == open_result) {
    return 0;
  }
  static const char *const names[] = {"Object", "Serializable", "java.io.Serializable",
                                      "Comparable"};
  size_t length = strcspn(kind, "<");
  for (size_t i = 0; i < sizeof names / sizeof *names; i++) {
    if (!strncmp(kind, names[i], length) && !names[i][length]) {
      return !lookup(j->units, names[i]);
    }
  }
  return 0;
}

/* The class of the box that a plain value of type FROM needs as a TARGET, or nothing.
 * A whole number is an Integer without a box. */
static const char *number_box(Java *j, const char *target, const char *from) {
  const char *box = unboxed_kind(j, target) ? target : boxed(from);
  return strcmp(boxed(from), from) && !strcmp(boxed(target), target) &&
                 strcmp(target, "void") && strcmp(target, "var") && *target &&
                 object_kind(j, box)
             ? box
             : NULL;
}

/* The text of an array in an array. */
static const char kind_text_support[] =
    "function $kindText(k:string,v:any):string{if(v===null||v===undefined)return "
    "'null';if(!Array.isArray(v))return k==='Float'?$floatText(v):"
    "k==='Double'?$builderDecimal(v):k==='Character'?String.fromCharCode(v):String(v);"
    "const all:any=v;let text='';"
    "for(let i=0;i<all.length;i++)text+=(i?', ':'')+$kindText(k,all[i]);"
    "return '['+text+']';} ";

/* Whether KIND is java.lang.Number. */
static int number_class(Java *j, const char *kind) {
  return !strcmp(kind, "Number") && !lookup(j->declared_types, kind) &&
         !lookup(j->units, kind);
}

/* Makes the object written since START a box of the class NAME, as a cast does. */
static void cast_box(Java *j, size_t start, const char *name) {
  j->boxes |= 1;
  wrap(j, start, format(j, "$castBox('%s',", name), ")");
}

/* The value of a pattern for KIND, written as VALUE. */
/* The type of a variable of type KIND, which can be an array. */
static const char *stored_type(Java *j, const char *kind) {
  size_t length = strlen(kind), n = length;
  while (n > 2 && kind[n - 1] == ']' && kind[n - 2] == '[') {
    n -= 2;
  }
  return n == length ? mapped_type(j, kind)
                     : format(j, "%s%s", mapped_type(j, piece(j, kind, n)), kind + n);
}

static const char *pattern_value(Java *j, const char *kind, const char *value) {
  if (!unboxed_kind(j, kind) || !strcmp(kind, "Boolean")) {
    return format(j, "%s as %s", value, stored_type(j, kind));
  }
  j->boxes |= 1;
  return format(j, "$castBox('%s',%s)", kind, value);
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
static const char *object_member(Java *j, size_t start, const char *kind,
                                 const char *name);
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
  if (other == 1) { /* equals takes any object. */
    return object_member(j, start, kind, name);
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
  use_wrappers(j);
  if (other == 2) {
    write_word(j, ",");
    size_t at = j->length;
    const char *given = operation(j, 2);
    if (holds_box(j, given)) {
      unbox(j, at, given);
    }
    expect(j, ")");
    wrap(j, start, format(j, "$boxCompare('%s',", kind), ")");
    return "int";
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
