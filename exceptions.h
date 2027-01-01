/* ---- Exceptions of the program and catch clauses ---- */

static const char own_error_support[] =
    "class $OwnError extends $JavaThrowable { baseName:string='RuntimeException'; "
    "constructor(...a:any[]){const c=a.length===1&&a[0]!==null&&typeof a[0]==='object'"
    "?a[0]:a.length>1?a[1]:null;"
    "super('',a.length===1&&c!==null?$errorText(c):a.length?a[0]:null,c,false);} } ";

/* The errors of the engine, of libraries and of Java each have their own form. */
static const char error_text_support[] =
    "function $errorName(e:any):string{"
    "let n:string=typeof e.typeName==='string'?e.typeName:"
    "typeof e.name==='string'&&e.name!=='Error'?e.name:e.message;"
    /* A helper writes 'NumberFormatException: the message'. */
    "const at=n.indexOf('Exception: ');if(at>0&&n.indexOf(' ')===at+10)"
    "n=n.substring(0,at+9);"
    "if(n==='Array index out of bounds')return 'ArrayIndexOutOfBoundsException';"
    "if(n==='TypeError')return 'NullPointerException';"
    "if(n.startsWith('stack overflow'))return 'StackOverflowError';"
    "return n.substring(n.lastIndexOf('.')+1);} "
    "function $errorMessage(e:any):string|null{"
    "if(typeof e.getMessage==='function')return e.getMessage();"
    "const n=$errorName(e);if(n==='ArithmeticException')return '/ by zero';"
    "const m=e.message;if(m===undefined||m===null||m===n)return null;"
    "return m.startsWith(n+': ')?m.substring(n.length+2):m;} "
    "function $errorClass(e:any):string{"
    "if(typeof e.typeName==='string')return e.typeName;const n=$errorName(e);"
    "return (n==='GdxRuntimeException'||n==='SerializationException'?"
    "'com.badlogic.gdx.utils.':n==='IOException'?'java.io.':"
    "n.includes('Format')&&n!=='NumberFormatException'?'java.util.':'java.lang.')+n;} "
    "function $errorCause(e:any):any{return typeof "
    "e.getCause==='function'?e.getCause():"
    "e.cause===undefined?null:e.cause;} "
    "function $errorText(e:any):string{if(e===null)return 'null';"
    "if(typeof e.typeName==='string')return e.toString();"
    "const full=$errorClass(e),m=$errorMessage(e);"
    "return m===null?full:full+': '+m;} ";

/* The JDK exception that KIND names, or nothing. */
static const char *throwable_named(Java *j, const char *kind) {
  const Name *import = lookup(j->declared_types, kind);
  const char *full = strchr(kind, '.')        ? kind
                     : import && import->type ? import->type
                                              : format(j, "java.lang.%s", kind);
  const Name *class = class_of(j, kind);
  return (!class || class == import) && throwable_type(full) ? full : NULL;
}

/* The simple name of the JDK exception that CLASS extends, directly or not. */
static const char *throwable_base(Java *j, Name *class, int *direct) {
  for (int depth = 0; class && class->base && !class->prefix && depth < 60; depth++) {
    const char *base = class->base;
    const Name *import = lookup(j->declared_types, base);
    const char *full = strchr(base, '.')        ? base
                       : import && import->type ? import->type
                                                : format(j, "java.lang.%s", base);
    *direct = !depth;
    if (throwable_type(full) && !(import && !import->type)) {
      return strrchr(full, '.') + 1;
    }
    class = class_of(j, seen_kind(j, class, base));
  }
  return NULL;
}

/* The name that the exception and its base have in catch clauses and in text. */
static void throwable_names(Java *j) {
  int direct = 0;
  const char *base = throwable_base(j, j->descriptor, &direct);
  if (!base) {
    return;
  }
  write_word(j, format(j, "typeName: string = '%s%s%s';", j->package ? j->package : "",
                       j->package ? "." : "", j->owner));
  if (direct) {
    write_word(j, format(j, "baseName: string = '%s';", base));
  }
}

/* A single clause for a JDK exception needs no choice. */
static int several_catches(Java *j) {
  Lexer look = j->l;
  lex_next(&look);
  const char *name = look.token.text;
  if (token_is(&look, "final")) {
    return 1;
  }
  for (unsigned depth = 1; depth && look.token.kind != TOK_END; lex_next(&look)) {
    if (token_is(&look, "|")) {
      return 1;
    }
    depth += token_is(&look, "(");
    depth -= token_is(&look, ")");
  }
  const Name *import = lookup(j->declared_types, name);
  int known = (import && import->type) ||
              throwable_type(format(j, "java.lang.%s", name)) ||
              !strcmp(name, "java") || !strcmp(name, "javax");
  if (!token_is(&look, "{") || (!throwable_named(j, name) && class_of(j, name)) ||
      !known || !strcmp(name, "Throwable")) {
    return 1;
  }
  unsigned depth = 0;
  do {
    depth += token_is(&look, "{");
    depth -= token_is(&look, "}");
    lex_next(&look);
  } while (depth && look.token.kind != TOK_END);
  return token_is(&look, "catch");
}

static const char *caught_test(Java *j, const char *error, const char *name) {
  Name *class = throwable_named(j, name) ? NULL : class_of(j, name);
  if (class && !class->prefix) {
    return format(j, "%s instanceof %s", error, static_name(j, class));
  }
  const char *simple = strrchr(name, '.');
  j->typed_catches = 1;
  return format(j, "$javaCatches(%s, '%s')", error, simple ? simple + 1 : name);
}

static void catch_clauses(Java *j) {
  const char *error = format(j, "$error%u", ++j->serial);
  write_word(j, format(j, "catch (%s: any) {", error));
  do {
    const char *test = "", *name;
    int types = 0;
    expect(j, "(");
    take(j, "final");
    do {
      qualify(j);
      reference(j, 1);
      name = identifier(j);
      while (take(j, ".")) {
        name = format(j, "%s.%s", name, identifier(j));
      }
      test =
          format(j, "%s%s%s", test, types++ ? " || " : "", caught_test(j, error, name));
    } while (take(j, "|"));
    const Name *class = types == 1 ? class_of(j, name) : NULL;
    const char *kind = class && !class->prefix ? name : "$caught";
    write_word(j, format(j, "if (%s) {", test));
    Name *scope = j->locals;
    const char *key = declare_local(j, identifier(j), kind);
    write_word(j, format(j, "const %s: %s = %s;", key,
                         *kind == '$' ? "any" : mapped_type(j, kind), error));
    expect(j, ")");
    block(j);
    j->locals = scope;
    write_word(j, "} else");
  } while (take(j, "catch"));
  write_word(j, format(j, "throw %s; }", error));
  if (take(j, "finally")) {
    write_word(j, "finally");
    block(j);
  }
}

/* A method of java.lang.Throwable, for an error written since START. */
static const char *caught_member(Java *j, size_t start, const char *name) {
  static const char *const methods[][3] = {
      {"getMessage", "$errorMessage(", "String"},
      {"getLocalizedMessage", "$errorMessage(", "String"},
      {"toString", "$errorText(", "String"},
      {"getCause", "$errorCause(", "Throwable"},
      {"printStackTrace", "$print($errorText(", "void"}};
  for (size_t i = 0; i < sizeof methods / sizeof *methods; i++) {
    if (!strcmp(name, methods[i][0]) && token_is(&j->l, "(") && after(j, ")")) {
      next(j);
      next(j);
      j->error_text = 1;
      int trace = !strcmp(name, "printStackTrace");
      j->console |= trace;
      wrap(j, start, methods[i][1], trace ? ")+'\\n',1)" : ")");
      return methods[i][2];
    }
  }
  return NULL;
}
