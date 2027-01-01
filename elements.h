/* ---- Elements of arrays ----
 * Java checks each index. A read costs a test for a missing element only, and a write
 * looks at the place first. Text without calls is written twice for that, and other
 * text goes to a function. */

typedef struct Element {
  size_t end;        /* Where the output of the element ends. */
  const char *root;  /* The array, */
  const char *at;    /* the indexes after it */
  const char *last;  /* and the last of them. */
  const char *array; /* The array that has the element. */
  const char *plain, *read;
  int count, pure, trusted;
} Element;

static const char element_support[] =
    "const $outside=(a:any,i:number):never=>{throw new "
    "Error('ArrayIndexOutOfBoundsException: Index '+i+"
    "' out of bounds for length '+a.length);}; "
    "const $slot=(a:any,i:number,k?:number):number=>{if(!(i>=0&&i<a.length))"
    "$outside(a,i);return k===undefined?i:$slot(a[i],k);}; "
    "const $miss=<T>(a:T[],i:number):T=>a[$slot(a,i)]; "
    "const $miss2=<T>(a:T[][],i:number,k:number):T=>$miss($miss(a,i),k); "
    "const $item=<T>(a:T[],i:number):T=>{const v=a[i];return v===undefined?$miss(a,i)"
    ":v;}; "
    "const $put=<T>(a:T[],i:number,v:T,check?:any):T=>a[$slot(a,i)]="
    "check?check(a,v):v; ";

static const char array_support[] =
    "const $newArray=<T>(n:number,v:T):T[]=>{if(n<0)throw new "
    "Error('NegativeArraySizeException: '+n);const a:T[]=[];a.length=n;"
    "return a.fill(v);}; ";

static const char *trimmed(Java *j, size_t start, size_t end) {
  while (start < end && strchr(" \n", j->buffer[start])) {
    start++;
  }
  while (end > start && strchr(" \n", j->buffer[end - 1])) {
    end--;
  }
  return piece(j, j->buffer + start, end - start);
}

/* Whether the output TEXT can be evaluated twice, or earlier: it calls and changes
 * nothing. */
static int pure_text(const char *text) {
  static const char *const safe[] = {
      "$miss",  "$miss2", "$javaI32",   "$javaF32",  "$javaMul32", "$longInt",
      "Number", "$unbox", "$unboxLong", "$boxFloat", "$boxDouble", "$boxLong"};
  static const char *const math[] = {"min",  "max",   "abs",   "floor", "ceil",
                                     "sqrt", "trunc", "round", "sign"};
  if (strlen(text) > 160) {
    return 0;
  }
  for (const char *p = text; *p;) {
    size_t n = 0;
    while (p[n] == '_' || p[n] == '$' || (p[n] >= '0' && p[n] <= '9') ||
           (p[n] >= 'a' && p[n] <= 'z') || (p[n] >= 'A' && p[n] <= 'Z')) {
      n++;
    }
    if (!n) {
      if (!strchr(" \n.[]()+-*/%&|^~<>!?:,", *p) ||
          ((*p == '+' || *p == '-') && p[1] == *p)) {
        return 0;
      }
      const char *before = p++;
      if (*before == ')' && p[strspn(p, " \n")] == '(') {
        return 0;
      }
      continue;
    }
    if (n == 4 && !strncmp(p, "Math", 4) && p[4] == '.') {
      for (size_t i = 0; i < sizeof math / sizeof *math && n == 4; i++) {
        size_t length = strlen(math[i]);
        n += !strncmp(p + 5, math[i], length) && p[5 + length] == '(' ? length + 1 : 0;
      }
      if (n == 4) {
        return 0;
      }
    } else if ((n == 3 && !strncmp(p, "new", 3)) ||
               (n == 5 && (!strncmp(p, "await", 5) || !strncmp(p, "yield", 5)))) {
      return 0;
    } else if (p[n + strspn(p + n, " \n")] == '(' && (*p < '0' || *p > '9')) {
      size_t i = 0, count = sizeof safe / sizeof *safe;
      while (i < count && (strlen(safe[i]) != n || strncmp(safe[i], p, n))) {
        i++;
      }
      if (i == count) {
        return 0;
      }
    }
    p += n;
  }
  return 1;
}

static int library_source(Java *j, const char *file);

/* ROOT is the output of an array. The library itself stays inside its own arrays. */
static void element_start(Java *j, Element *e, const char *root) {
  *e = (Element){.root = root, .at = "", .plain = root, .read = root};
  e->pure = pure_text(root);
  e->trusted = strchr(root, '.') && library_source(j, j->original->path);
}

/* KIND is the type of the element at INDEX. */
static void element_index(Java *j, Element *e, const char *index, const char *kind) {
  e->array = e->read;
  e->pure = e->pure && pure_text(index) && e->count < 2;
  e->plain = format(j, "%s[%s]", e->plain, index);
  e->at = e->count++ ? format(j, "%s, %s", e->at, index) : index;
  e->last = index;
  j->elements |= !e->trusted;
  if (e->trusted) {
    e->read = e->plain;
  } else if (!e->pure) {
    e->read = format(j, "$item<%s>(%s, %s)", storage_type(j, kind), e->array, index);
  } else if (e->count == 1) {
    e->read = format(j, "(%s ?? $miss(%s, %s))", e->plain, e->root, e->at);
  } else {
    const char *first = piece(j, e->at, strlen(e->at) - strlen(index) - 2);
    e->read = format(j, "(%s[%s]?.[%s] ?? $miss2(%s, %s))", e->root, first, index,
                     e->root, e->at);
  }
}

/* The output that stores VALUE, which CHECK can refuse. */
static const char *element_store(Java *j, const Element *e, const char *value,
                                 const char *check) {
  if (e->trusted) {
    return format(j, "%s = %s%s%s%s", e->plain, check ? check : "",
                  check ? format(j, "(%s,", e->array) : "", value, check ? ")" : "");
  }
  if (!e->pure || check || !pure_text(value)) {
    return format(j, "$put(%s, %s, %s%s%s)", e->array, e->last, value,
                  check ? ", " : "", check ? check : "");
  }
  const char *place = e->plain, *whole = e->root;
  if (e->count > 1) {
    const char *first = piece(j, e->at, strlen(e->at) - strlen(e->last) - 2);
    whole = format(j, "%s[%s]", e->root, first);
    place = format(j, "%s?.[%s]", whole, e->last);
  }
  return format(j, "%s[%s === undefined ? $slot(%s, %s) : %s] = %s", whole, place,
                e->root, e->at, e->last, value);
}

/* Whether the next token changes the element before it. */
static int changes_element(const Java *j) {
  const char *op = j->l.token.text;
  size_t n = j->l.token.kind == TOK_OPERATOR ? strlen(op) : 0;
  return n && ((op[n - 1] == '=' && strcmp(op, "==") && strcmp(op, "!=") &&
                strcmp(op, "<=") && strcmp(op, ">=")) ||
               !strcmp(op, "++") || !strcmp(op, "--"));
}

/* The element that the output ends with, if an operator is going to change it. */
static const Element *changed_element(Java *j) {
  const Element *e = j->element;
  j->element = NULL;
  return e && e->end == j->length ? e : NULL;
}

/* ---- Places that a statement reads and writes ---- */

typedef struct Place {
  const char *read, *write;
  const char *before, *after; /* What gives an object and an index their names. */
} Place;

/* The place of ELEMENT, or of the output NAME. Its parts are evaluated once. */
static Place place_of(Java *j, const Element *element, const char *name,
                      const char *kind) {
  if (element && (element->pure || element->trusted)) {
    return (Place){element->read, element->plain, "", ""};
  }
  if (element) {
    return (Place){"($a[$i] ?? $miss($a, $i))", "$a[$i]",
                   format(j, "(($a: %s[], $i: number) => ", storage_type(j, kind)),
                   format(j, ")(%s, %s)", element->array, element->last)};
  }
  size_t at = strlen(name);
  int depth = 0;
  while (at && !pure_text(name)) {
    at--;
    depth += name[at] == ')' || name[at] == ']';
    depth -= name[at] == '(' || name[at] == '[';
    if (!depth && name[at] == '.') {
      const char *field = format(j, "$o%s", name + at);
      return (Place){field, field, "(($o: any) => ",
                     format(j, ")(%s)", piece(j, name, at))};
    }
  }
  return (Place){name, name, "", ""};
}

/* The value VALUE of the type KIND with one more, or one less. */
static const char *stepped(Java *j, const char *value, const char *kind,
                           const char *op) {
  const char *sum = format(j, "%s %c 1", value, *op);
  if (!strcmp(kind, "long") && big_longs(j)) {
    j->longs = 1;
    return format(j, "$longAdd(%s, %c1)", value, *op);
  }
  if (!strcmp(kind, "float")) {
    j->numeric |= 1;
    return format(j, "$javaF32(%s)", sum);
  }
  return !strcmp(kind, "int")     ? format(j, "%s | 0", sum)
         : !strcmp(kind, "byte")  ? format(j, "(%s) << 24 >> 24", sum)
         : !strcmp(kind, "short") ? format(j, "(%s) << 16 >> 16", sum)
         : !strcmp(kind, "char")  ? format(j, "(%s) & 65535", sum)
                                  : sum;
}

/* Whether the value of the step since START is not used: it is a statement or the last
 * part of a for loop. */
static int step_statement(const Java *j, size_t start, int before) {
  Lexer look = j->l;
  if (!before) {
    lex_next(&look);
  }
  if (j->updates == start + 1 && (token_is(&look, ")") || token_is(&look, ","))) {
    return 1;
  }
  while (start && strchr(" \n", j->buffer[start - 1])) {
    start--;
  }
  return token_is(&look, ";") && start && strchr(";{}", j->buffer[start - 1]);
}

/* ++ or -- on ELEMENT or on the place written since START, before or after it. */
static void step_place(Java *j, size_t start, const Element *element, const char *kind,
                       const char *op, int before) {
  const char *boxed = unboxed_kind(j, kind), *plain = boxed ? boxed : kind;
  int unused = step_statement(j, start, before);
  Place place = place_of(j, element, trimmed(j, start, j->length), kind);
  const char *read = place.read, *made = "", *end = "";
  if (boxed) {
    const char *before, *after;
    box_reader(j, kind, &before, &after);
    read = format(j, "%s%s%s", before, read, after);
    made = object_kind(j, kind) ? box_maker(j, kind) : "";
    end = *made ? ")" : "";
  }
  j->length = start;
  if (unused || before || integral(plain)) {
    const char *now = format(j, "%s%s%s", made, stepped(j, read, plain, op), end);
    const char *set = format(j, "%s = %s", place.write, now);
    if (!unused && !before && *made) {
      set = format(
          j, "%s(%s)%s", made,
          stepped(j, format(j, "$unbox(%s)", set), plain, *op == '+' ? "-" : "+"), end);
    } else if (!unused && !before) {
      /* The old value comes back from the new one without a variable. */
      set = stepped(j, format(j, "(%s)", set), plain, *op == '+' ? "-" : "+");
    }
    write_word(j, format(j, unused && !*place.before ? "%s%s%s" : "(%s%s%s)",
                         place.before, set, place.after));
    return;
  }
  const char *body =
      format(j, "{ const $v = %s; %s = %s%s%s; return %s$v%s; }", read, place.write,
             made, stepped(j, "$v", plain, op), end, made, end);
  write_word(j, *place.before ? format(j, "%s%s%s", place.before, body, place.after)
                              : format(j, "(() => %s)()", body));
}
