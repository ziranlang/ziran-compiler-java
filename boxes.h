/* ---- Boxed numbers ----
 * An Integer, Float, Boolean and so on is the plain value or null. Its class is known
 * from the source, so only a value of type Number or Object loses it. There it is an
 * object with its class, except that a plain whole number is an Integer. */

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

/* Whether KIND is a primitive type or the class of its boxes. */
static int holds_number(Java *j, const char *kind) {
  return unboxed_kind(j, kind) || unboxed_kind(j, boxed(kind));
}

static void use_wrappers(Java *j) {
  j->wrappers = j->builders = j->math_calls = 1;
  j->numeric |= 3;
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

/* The box that a value of type FROM needs as a TARGET of type Number or Object, or
 * nothing. */
static const char *number_box(Java *j, const char *target, const char *from) {
  const char *box = unboxed_kind(j, from) ? from : boxed(from);
  if (!unboxed_kind(j, box)) {
    return NULL;
  }
  if (!strcmp(target, "Number") && !lookup(j->declared_types, target)) {
    return box;
  }
  if (!any_kind(j, target) || !strcmp(box, "Integer") || !strcmp(box, "Boolean")) {
    return NULL;
  }
  use_wrappers(j);
  return box;
}

/* The text of a collection whose type names the class of its numbers. */
static const char kind_text_support[] =
    "function $joinedText(k:string,v:any,s:string):string{let out='';"
    "const part=k.substring(k.indexOf('<')+1,k.length-1);"
    "for(let i=0;i<v.size;i++)out+=(i?s:'')+$kindText(part,v.get(i));return out;} "
    "function $kindText(k:string,v:any):string{if(v===null||v===undefined)return "
    "'null';const number=typeof v==='number';"
    "if(k==='Float'&&number)return $floatText(v);"
    "if(k==='Double'&&number)return $builderDecimal(v);"
    "if(k==='Character'&&number)return String.fromCharCode(v);"
    "const start=k.indexOf('<');if(start<0&&Array.isArray(v)){const all:any=v;let "
    "text='';"
    "for(let i=0;i<all.length;i++)text+=(i?', ':'')+$kindText(k,all[i]);"
    "return '['+text+']';}"
    "if(start<0||v.$box)return String(v);"
    "const a:string[]=[];let depth=0,s=start+1;"
    "for(let i=s;i<k.length;i++){const c=k.charAt(i);if(c==='<')depth++;"
    "else if(c==='>'&&depth>0)depth--;else if(depth===0&&(c===','||c==='>')){"
    "a.push(k.substring(s,i).trim());s=i+1;}}"
    "if(number)return $kindText(a[0],v);"
    "if(typeof v.get==='function'&&typeof v.size==='number'&&a.length===1)"
    "return '['+$joinedText(k,v,', ')+']';"
    "if(a.length===2){if(typeof v.getKey==='function')"
    "return $kindText(a[0],v.getKey())+'='+$kindText(a[1],v.getValue());"
    "if(typeof v.entrySet!=='function')return String(v);let out='';"
    "for(const i=v.entrySet().iterator();i.hasNext();){const e=i.next();"
    "out+=(out?', ':'')+(e.getKey()===v?'(this Map)':$kindText(a[0],e.getKey()))+'='+"
    "(e.getValue()===v?'(this Map)':$kindText(a[1],e.getValue()));}"
    "return '{'+out+'}';}"
    "if(typeof v.isPresent==='function')return v.isPresent()?"
    "'Optional['+$kindText(a[0],v.get())+']':'Optional.empty';"
    "if(typeof v.compareAndSet==='function')return $kindText(a[0],v.get());"
    "if(Array.isArray(v)){const all:any=v;let text='';for(let i=0;i<all.length;i++)"
    "text+=(i?', ':'')+$kindText(a[0],all[i]);return '['+text+']';}"
    "if(typeof v.iterator!=='function'||typeof v.size!=='function')return String(v);"
    "let out='';for(const i=v.iterator();i.hasNext();){const e=i.next();"
    "out+=(out?', ':'')+(e===v?'(this Collection)':$kindText(a[0],e));}"
    "return '['+out+']';} ";

/* Whether CLASS of libGDX is a list with the text of one. */
static int listed_kind(const Name *class) {
  static const char *const names[] = {"Array", "SnapshotArray", "DelayedRemovalArray",
                                      "Queue"};
  const char *simple = strrchr(class->name, '.');
  for (size_t i = 0; simple && i < sizeof names / sizeof *names; i++) {
    if (!strcmp(simple + 1, names[i])) {
      return 1;
    }
  }
  return 0;
}

/* Whether KIND is a collection of numbers whose text depends on their class. */
static int holds_reals(Java *j, const char *kind) {
  const char *arguments = strchr(kind, '<');
  int found = 0;
  for (const char *p = arguments; p && *p && !found;) {
    size_t n = strcspn(p, "<>, ");
    found = (n == 5 && !strncmp(p, "Float", n)) ||
            (n == 6 && !strncmp(p, "Double", n)) ||
            (n == 9 && !strncmp(p, "Character", n));
    p += n ? n : 1;
  }
  if (!found || kind[strlen(kind) - 1] != '>') {
    return 0;
  }
  const char *owner = piece(j, kind, (size_t)(arguments - kind));
  const Name *class = class_of(j, owner);
  return any_kind(j, kind) || shipped_kind(j, owner) ||
         (class && class->prefix && listed_kind(class));
}

static const char object_box_support[] =
    "function $boxIs(t:string,v:any):boolean{"
    "if(v===null||v===undefined)return false;"
    "if(t==='Number')return typeof v==='number'||typeof v==='bigint'||v.$box?"
    "v.$box!=='Character'&&v.$box!=='Boolean':"
    "typeof v.doubleValue==='function'&&typeof v.longValue==='function';"
    "if(typeof v==='bigint')return t==='Long';"
    "if(typeof v==='number')return Number.isInteger(v)?t==='Integer':"
    "t==='Float'||t==='Double';return v.$box===t;} "
    "function $unboxAs(t:string,v:any):any{if(v===null||v===undefined)return null;"
    "if(v.$box===t)return v.v;"
    "if(typeof v==='bigint'?t!=='Long':typeof v!=='number'||t==='Integer'&&"
    "!Number.isInteger(v))throw new Error('ClassCastException');return v;} ";

/* Whether KIND is java.lang.Number. */
static int number_class(Java *j, const char *kind) {
  return !strcmp(kind, "Number") && !lookup(j->declared_types, kind) &&
         !lookup(j->units, kind);
}

/* Takes a number of class NAME out of the object written since START. */
static void unbox_object(Java *j, size_t start, const char *name) {
  j->object_boxes = 1;
  wrap(j, start, format(j, "$unboxAs('%s',", name), ")");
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
  if (number_class(j, kind)) {
    use_wrappers(j);
    return format(j, "$asNumber(%s)", value);
  }
  if (!unboxed_kind(j, kind) || !strcmp(kind, "Boolean")) {
    return format(j, "%s as %s", value, stored_type(j, kind));
  }
  j->object_boxes = 1;
  return format(j, "$unboxAs('%s',%s)", kind, value);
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
