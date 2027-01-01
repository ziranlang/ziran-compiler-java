/* ---- Methods of java.lang.Object and java.lang.System ---- */

/* Strings, numbers and booleans have the order of their classes. */
static const char compare_support[] =
    "function $javaCompare(a:any,b:any):number{"
    "if(a===null||b===null)throw new Error('NullPointerException');"
    "if(typeof a==='string'){const n=Math.min(a.length,b.length);"
    "for(let i=0;i<n;i++){const d=a.charCodeAt(i)-b.charCodeAt(i);if(d!==0)return d;}"
    "return a.length-b.length;}"
    "if(typeof a==='object')return a.compareTo(b);return a<b?-1:a>b?1:0;} ";

static const char *comparable_member(Java *j, size_t start, const char *kind,
                                     const char *name) {
  const Name *parameter = type_variable(j, kind);
  const char *bound = parameter ? parameter->type : kind;
  if (strcmp(name, "compareTo") || !token_is(&j->l, "(") || !bound ||
      !comparable_kind(j, bound)) {
    return NULL;
  }
  next(j);
  j->comparisons = 1;
  write_word(j, ",");
  size_t at = j->length;
  const char *given = operation(j, 2);
  if (box_object(j, given)) {
    unbox(j, at, given);
  }
  expect(j, ")");
  wrap(j, start, "$javaCompare(", ")");
  return "int";
}

static int error_kind(Java *j, const char *kind);

/* A method that every object has, for a value written since START. */
static const char *object_member(Java *j, size_t start, const char *kind,
                                 const char *name) {
  int call = !strcmp(name, "equals") ? 1 : !strcmp(name, "hashCode") ? 2 : 3;
  if (!token_is(&j->l, "(") || (call == 3 && strcmp(name, "toString"))) {
    return NULL;
  }
  if (call == 3 && holds_reals(j, kind)) {
    next(j);
    if (take(j, ")")) {
      number_text(j, start, kind);
    } else { /* Array.toString(separator) */
      write_word(j, ",");
      expression(j, "String");
      expect(j, ")");
      text_function(j, kind);
      wrap(j, start, format(j, "$joinedText('%s',", kind), ")");
    }
    return "String";
  }
  if (strcmp(kind, "Object") && !type_variable(j, kind)) {
    const Name *class = class_of(j, kind);
    if (class ? find_member(j, kind, name, 1) != NULL : !error_kind(j, kind)) {
      return NULL;
    }
    /* The objects of a library write their own text. */
    if (!class) {
      if (call == 3) {
        return NULL;
      }

    } else if (class->prefix
                   ? call == 3
                   : class->is_record || (class->is_enum && call != 2) ||
                         (class->is_interface && !class->home && !class->members)) {
      return NULL;
    }
  }
  next(j);
  j->objects = 1;
  if (call == 1) {
    write_word(j, ",");
    size_t at = j->length;
    const char *given = operation(j, 2);
    if (box_object(j, given)) {
      given = unbox(j, at, given);
    }
    if (holds_number(j, given)) {
      convert(j, at, "Object", given);
    }
  }
  expect(j, ")");
  wrap(j, start,
       call == 1   ? "$equalTo("
       : call == 2 ? "$hashOf("
                   : "$objectText(",
       ")");
  return call == 1 ? "boolean" : call == 2 ? "int" : "String";
}

/* wait, notify or notifyAll of the object that the text since START gives. */
static int monitor_member(Java *j, size_t start, const char *name) {
  int all = !strcmp(name, "notifyAll");
  if (!strcmp(name, "wait") && take(j, "(")) {
    j->threads = 1;
    wrap(j, start, "$Turn.rest(", ",");
    if (token_is(&j->l, ")")) {
      write_word(j, "0");
    } else {
      expression(j, "long");
    }
    if (take(j, ",")) {
      /* Nanoseconds are less than a turn. */
      write_word(j, "+ 0 *");
      expression(j, "int");
    }
    expect(j, ")");
    write_word(j, ")");
    return 1;
  }
  if ((all || !strcmp(name, "notify")) && after(j, ")") && take(j, "(")) {
    expect(j, ")");
    wrap(j, start, monitor_call(j, "wake"), all ? ",true)" : ",false)");
    return 1;
  }
  return 0;
}

static int own_monitor_call(Java *j) {
  const char *name = j->l.token.kind == TOK_NAME ? j->l.token.text : "";
  return j->descriptor && after(j, "(") &&
         (!strcmp(name, "wait") || !strcmp(name, "notify") ||
          !strcmp(name, "notifyAll")) &&
         !find_member(j, own_kind(j, j->descriptor), name, 1);
}

/* Whether a call without a receiver names a method of java.lang.Object that the class
 * does not have itself. */
static int own_object_call(Java *j) {
  Name *class = j->descriptor;
  int hash = token_is(&j->l, "hashCode");
  return class && after(j, "(") &&
         (hash || token_is(&j->l, "toString") || token_is(&j->l, "equals")) &&
         !class->is_record && (hash || !class->is_enum) && !class->is_interface &&
         !find_member(j, own_kind(j, class), j->l.token.text, 1);
}

static const char copy_support[] =
    "function $copyObject(x:any,kind:any):any{if(x['[[java:java.lang.Cloneable]]']!=="
    "true)throw new Error('CloneNotSupportedException: '+kind(x).getName());return "
    "Object.assign(Object.create(Object.getPrototypeOf(x)),x);} ";

/* Whether clone() on an object of KIND is the one of java.lang.Object, which a class
 * can call for its own objects. */
static int copied_object(Java *j, const char *kind) {
  Name *class = class_of(j, kind);
  return class && !class->prefix && !class->is_interface && !class->is_enum &&
         kind[strlen(kind) - 1] != ']' && !find_member(j, kind, "clone", 1);
}

/* Calls clone() of java.lang.Object for the value from START on. */
static const char *copy_object(Java *j, size_t start) {
  expect(j, "(");
  expect(j, ")");
  j->copies = 1;
  class_object(j, "String");
  wrap(j, start, "$copyObject(", ", $getClass)");
  return "Object";
}

/* super.toString(), super.hashCode(), super.equals(x) or super.clone() where no base
 * class has such a method of its own: what java.lang.Object does. Returns the kind of
 * the result. */
static const char *super_object_call(Java *j, size_t start) {
  Name *class = j->descriptor, *base = NULL;
  Lexer look = j->l;
  if (!class || class->is_interface || !token_take(&look, "super") ||
      !token_take(&look, ".")) {
    return NULL;
  }
  const char *name = look.token.text;
  int text = token_is(&look, "toString"), hash = token_is(&look, "hashCode"), direct,
      copy = token_is(&look, "clone");
  if (!text && !hash && !copy && !token_is(&look, "equals")) {
    return NULL;
  }
  lex_next(&look);
  if (!token_is(&look, "(")) {
    return NULL;
  }
  if (class->base && strcmp(class->base, "Object")) {
    base = class_of(j, class->base);
    if (!base || base->prefix || throwable_base(j, class, &direct) ||
        find_member(j, class->base, name, 1)) {
      return NULL;
    }
  }
  if (text && (class->is_enum || (base && base->is_enum))) {
    return NULL;
  }
  next(j);
  next(j);
  next(j);
  if (copy) {
    write_word(j, "this");
    return copy_object(j, start);
  }
  j->plain_texts = 1;
  if (text) {
    write_word(j, "this");
    object_class(j, start, j->owner, 0);
    wrap(j, start, "$plainText(this,", ".getName())");
    return "String";
  }
  expect(j, "(");
  if (hash) {
    write_word(j, "$identity(this)");
  } else {
    write_word(j, "((this as any) === (");
    expression(j, "Object");
    write_word(j, "))");
  }
  expect(j, ")");
  return hash ? "int" : "boolean";
}

/* The text of an object whose class has no toString: its class and its hash code. */
static void plain_text(Java *j) {
  Name *class = j->descriptor;
  const char *own = library_folder(j);
  int direct;
  if (class->is_interface || class->is_enum || class->is_record ||
      (class->base && !class_of(j, class->base)) || throwable_base(j, class, &direct) ||
      (own && !strncmp(j->original->path, own, strlen(own)) &&
       (class->is_abstract || !strcmp(j->package, "java.lang"))) ||
      find_member(j, own_kind(j, class), "toString", 1)) {
    return;
  }
  j->plain_texts = 1;
  write_word(j, format(j, "toString(): string { return $plainText(this, '%s'); }",
                       binary_name(j, j->owner)));
}

static const char system_support[] =
    "function $arrayCopy(a:any,i:number,b:any,k:number,n:number):void{"
    "if(a===null||b===null)throw new Error('NullPointerException');"
    "if(i<0||k<0||n<0||i+n>a.length||k+n>b.length)"
    "throw new Error('ArrayIndexOutOfBoundsException');"
    "if(a===b&&i<k)for(let x=n-1;x>=0;x--)b[k+x]=a[i+x];"
    "else for(let x=0;x<n;x++)b[k+x]=a[i+x];} ";

static const char *system_call(Java *j) {
  static const char *const calls[][3] = {
      {"currentTimeMillis", "Date.now()", "long"},
      {"nanoTime", "Math.floor(performance.now() * 1000000)", "long"},
      {"lineSeparator", "'\\n'", "String"}};
  Lexer look = j->l;
  if (!token_take(&look, "System") || !token_take(&look, ".") ||
      lookup(j->declared_types, "System")) {
    return NULL;
  }
  if (token_is(&look, "arraycopy")) {
    while (!token_is(&j->l, "(")) {
      next(j);
    }
    j->system |= 1;
    write_word(j, "$arrayCopy");
    arguments(j);
    return "void";
  }
  if (token_is(&look, "identityHashCode")) {
    while (!token_is(&j->l, "(")) {
      next(j);
    }
    next(j);
    j->objects = 1;
    write_word(j, "$identity(");
    expression(j, "Object");
    expect(j, ")");
    write_word(j, ")");
    return "int";
  }
  static const char *const values[][4] = {
      {"getProperty", "$System.get", ",null as any", "String"},
      {"setProperty", "$System.set", "", "String"},
      {"clearProperty", "$System.set", ",null as any", "String"},
      {"getenv", "$System.environment", "", "String"},
      {"exit", NULL, "", "void"}};
  for (size_t i = 0; i < sizeof values / sizeof *values; i++) {
    if (token_is(&look, values[i][0])) {
      while (!token_is(&j->l, "(")) {
        next(j);
      }
      next(j);
      if (values[i][1]) {
        j->system |= 2;
      }
      write_word(j, values[i][1] ? format(j, "%s(", values[i][1]) : exit_call(j));
      int given = 1;
      expression(j, values[i][1] ? "String" : "int");
      for (; take(j, ","); given++) {
        write_word(j, ",");
        expression(j, "String");
      }
      expect(j, ")");
      write_word(j, given > 1 ? ")" : format(j, "%s)", values[i][2]));
      return values[i][3];
    }
  }
  for (size_t i = 0; i < sizeof calls / sizeof *calls; i++) {
    if (token_is(&look, calls[i][0])) {
      while (!token_is(&j->l, ")")) {
        next(j);
      }
      next(j);
      int taken = lookup(j->units, "Date") || lookup(j->declared_types, "Date");
      write_word(j, !i && taken ? "globalThis.Date.now()" : calls[i][1]);
      return calls[i][2];
    }
  }
  return NULL;
}
