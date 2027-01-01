/* ---- java.util.Comparator ---- */

static const char comparator_support[] =
    "const $comparator=(f:any):$JavaFn=>new $JavaFn(f); "
    "const $comparing=(key:any,call:string,order?:any):$JavaFn=>{"
    "if(key===null||order===null)throw new Error('NullPointerException');"
    "return $comparator((a:any,b:any)=>{const x=key[call](a),y=key[call](b);"
    "return order===undefined?$javaCompare(x,y):order.compare(x,y);});}; "
    "const $thenBy=(first:any,second:any):$JavaFn=>{"
    "if(second===null)throw new Error('NullPointerException');"
    "return $comparator((a:any,b:any)=>first.compare(a,b)||second.compare(a,b));}; "
    "const $reversed=(order:any):$JavaFn=>"
    "$comparator((a:any,b:any)=>order.compare(b,a)); "
    "const $nullsAt=(order:any,sign:number):$JavaFn=>$comparator((a:any,b:any)=>"
    "a===null?(b===null?0:sign):b===null?-sign:order===null?0:order.compare(a,b)); "
    "const $naturalOrder=$comparator($javaCompare); "
    "const $caseOrder=$comparator((a:any,b:any)=>{const n=Math.min(a.length,b.length);"
    "for(let i=0;i<n;i++){let x=a.charAt(i).toUpperCase(),y=b.charAt(i).toUpperCase();"
    "if(x!==y){x=x.toLowerCase();y=y.toLowerCase();"
    "if(x!==y)return x.charCodeAt(0)-y.charCodeAt(0);}}return a.length-b.length;}); ";

static int comparator_kind(const char *kind) {
  return kind && !strncmp(kind, "java.util.Comparator", 20) &&
         (!kind[20] || kind[20] == '<');
}

/* What a comparator compares whose first key extractor comes next: the type that the
 * lambda or the reference names, or the one that the place expects. */
static const char *compared_kind(Java *j) {
  const char *named = lambda_parameter_kind(j, 0);
  if (named) {
    return named;
  }
  const char *kind =
      comparator_kind(j->expected) ? kind_argument(j, j->expected, 0) : NULL;
  return kind ? kind : "Object";
}

/* A key extractor and perhaps the order of its keys, after the opening parenthesis. */
static void comparator_key(Java *j, const char *form, const char *element) {
  static const char *const forms[][4] = {
      {"", "Function", ",Object", "apply"},
      {"Int", "ToIntFunction", "", "applyAsInt"},
      {"Long", "ToLongFunction", "", "applyAsLong"},
      {"Double", "ToDoubleFunction", "", "applyAsDouble"}};
  int i = 0;
  while (i < 3 && strcmp(form, forms[i][0])) {
    i++;
  }
  write_word(j, "$comparing(");
  expression(
      j, format(j, "java.util.function.%s<%s%s>", forms[i][1], element, forms[i][2]));
  write_word(j, format(j, ",'%s'", forms[i][3]));
  if (take(j, ",")) {
    write_word(j, ",");
    expression(j, "java.util.Comparator<Object>");
  }
  write_word(j, ")");
}

static const char *comparator_of(Java *j, const char *element) {
  j->functions = j->comparisons = j->comparators = 1;
  return format(j, "java.util.Comparator<%s>", element);
}

/* Comparator.comparing and the other static methods, and the order of String. */
static const char *comparator_call(Java *j) {
  if (j->l.token.kind != TOK_NAME) {
    return NULL;
  }
  if (token_is(&j->l, "String") && after(j, ".") && !lookup(j->locals, "String")) {
    Lexer look = j->l;
    lex_next(&look);
    lex_next(&look);
    if (!token_is(&look, "CASE_INSENSITIVE_ORDER")) {
      return NULL;
    }
    next(j);
    next(j);
    next(j);
    write_word(j, "$caseOrder");
    return comparator_of(j, "String");
  }
  Lexer look;
  const char *name = sdk_call(j, "java.util.Comparator", &look);
  if (!name) {
    return NULL;
  }
  while (j->l.token.start < look.token.start) {
    next(j);
  }
  expect(j, "(");
  const char *element;
  if (!strncmp(name, "comparing", 9)) {
    element = compared_kind(j);
    comparator_key(j, name + 9, element);
  } else if (!strcmp(name, "nullsFirst") || !strcmp(name, "nullsLast")) {
    write_word(j, "$nullsAt(");
    const char *kind = operation(j, 2);
    write_word(j, !strcmp(name, "nullsFirst") ? ",-1)" : ",1)");
    element = comparator_kind(kind) ? kind_argument(j, kind, 0) : NULL;
  } else {
    element = comparator_kind(j->expected) ? kind_argument(j, j->expected, 0) : NULL;
    write_word(j, !strcmp(name, "reverseOrder") ? "$reversed($naturalOrder)"
                                                : "$naturalOrder");
  }
  expect(j, ")");
  return comparator_of(j, element ? element : "Object");
}

/* Whether the argument that comes next is a comparator rather than a key extractor. */
static int second_order(Java *j, const char *element) {
  int parameters = lambda_parameters(j);
  if (parameters != LAMBDA_REFERENCE) {
    return parameters == 2;
  }
  Lexer end;
  if (!reference_path(j, &end) || !class_of(j, element)) {
    return 0;
  }
  lex_next(&end);
  lex_next(&end);
  Name *methods = NULL;
  collect_members(j, element, end.token.text, 1, &methods, 0);
  for (Name *m = methods; m; m = m->next) {
    if (fits(m, m->is_static ? 1 : 0)) {
      return 0;
    }
  }
  return methods != NULL;
}

/* A default method of the comparator that is written since START. */
static const char *comparator_method(Java *j, size_t start, const char *kind,
                                     const char *name) {
  const char *element = kind_argument(j, kind, 0);
  element = element ? element : "Object";
  if (!strcmp(name, "reversed")) {
    expect(j, "(");
    wrap(j, start, "$reversed(", "");
  } else if (!strncmp(name, "thenComparing", 13)) {
    expect(j, "(");
    wrap(j, start, "$thenBy(", ",");
    if (name[13]) {
      comparator_key(j, name + 13, element);
    } else if (second_order(j, element)) {
      expression(j, kind);
    } else if (lambda_parameters(j) != LAMBDA_NONE) {
      comparator_key(j, "", element);
    } else {
      size_t at = j->length;
      const char *given = operation(j, 2);
      if (!comparator_kind(given) && function_type(given)) {
        wrap(j, at, "$comparing(", ",'apply'");
        if (take(j, ",")) {
          write_word(j, ",");
          expression(j, "java.util.Comparator<Object>");
        }
        write_word(j, ")");
      }
    }
  } else {
    return NULL;
  }
  expect(j, ")");
  write_word(j, ")");
  return comparator_of(j, element);
}

/* The Comparator that a class of the program implements, or NULL. */
static const char *implemented_comparator(Java *j, Name *class, const char *kind,
                                          unsigned depth) {
  if (!class || class->prefix || depth > 60) {
    return NULL;
  }
  const char *found = NULL;
  if (class->base) {
    const char *base = with_arguments(j, class, kind, seen_kind(j, class, class->base));
    found = implemented_comparator(j, class_of(j, base), base, depth + 1);
  }
  for (Name *i = class->interfaces; i && !found; i = i->next) {
    const char *base = with_arguments(j, class, kind, seen_kind(j, class, i->name));
    Name *declared = lookup(j->declared_types, piece(j, base, strcspn(base, "<")));
    const char *full = declared && declared->type ? declared->type : base;
    found = !strncmp(full, "java.util.Comparator", 20)
                ? format(j, "java.util.Comparator%s",
                         strchr(base, '<') ? strchr(base, '<') : "")
                : implemented_comparator(j, class_of(j, base), base, depth + 1);
  }
  return found;
}

/* A default method of Comparator on an object whose class does not override it. */
static const char *own_comparator(Java *j, size_t start, const char *kind,
                                  const char *name) {
  if ((strcmp(name, "reversed") && strncmp(name, "thenComparing", 13)) ||
      !token_is(&j->l, "(") || !class_of(j, kind) || find_member(j, kind, name, 1)) {
    return NULL;
  }
  const char *order = implemented_comparator(j, class_of(j, kind), kind, 0);
  return order ? comparator_method(j, start, order, name) : NULL;
}
