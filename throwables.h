/* The generated masks describe direct superclass delegation all the way to
 * Throwable. Specialized exception constructors are not covered by this path. */
struct ThrowableType {
  const char *name;
  unsigned signatures;
};

#include "jdk_throwables.h"

/* Preserve the generated constructor mask convention (empty, message,
 * cause, pair). Detail constructors also accept class-specific arguments. */
enum { DETAIL = 16 };

static const ThrowableType detailed_throwables[] = {
    {"java.lang.ArrayIndexOutOfBoundsException", DETAIL | 3},
    {"java.lang.AssertionError", DETAIL | 15},
    {"java.lang.BootstrapMethodError", 15},
    {"java.lang.ClassNotFoundException", DETAIL | 11},
    {"java.lang.EnumConstantNotPresentException", DETAIL | 8},
    {"java.lang.ExceptionInInitializerError", DETAIL | 7},
    {"java.lang.IndexOutOfBoundsException", DETAIL | 3},
    {"java.lang.NullPointerException", 3},
    {"java.lang.StringIndexOutOfBoundsException", DETAIL | 3},
    {"java.lang.TypeNotPresentException", DETAIL | 8},
    {"java.lang.annotation.IncompleteAnnotationException", DETAIL | 8},
    {"java.lang.reflect.InvocationTargetException", DETAIL | 12},
    {"java.lang.reflect.UndeclaredThrowableException", DETAIL | 12},
};

static const ThrowableType *throwable_type(const char *name) {
  if (!strncmp(name, "java.lang.", 10)) {
    for (size_t i = 0; i < sizeof detailed_throwables / sizeof *detailed_throwables;
         i++) {
      if (!strcmp(name, detailed_throwables[i].name)) {
        return &detailed_throwables[i];
      }
    }
  }
  size_t low = 0, high = sizeof jdk_throwables / sizeof *jdk_throwables;
  while (low < high) {
    size_t middle = low + (high - low) / 2;
    int order = strcmp(name, jdk_throwables[middle].name);
    if (!order) {
      return &jdk_throwables[middle];
    }
    if (order < 0) {
      high = middle;
    } else {
      low = middle + 1;
    }
  }
  return NULL;
}

static const ThrowableType *throwable_constructor(Java *j) {
  Lexer look = j->l;
  lex_next(&look);
  if (look.token.kind != TOK_NAME) {
    return NULL;
  }
  const char *name = look.token.text;
  Name *import = lookup(j->declared_types, name);
  if (import) {
    if (!import->type) {
      return NULL;
    }
    name = import->type;
  }
  lex_next(&look);
  if (!import && token_is(&look, "(")) {
    name = format(j, "java.lang.%s", name);
  }
  while (token_take(&look, ".") && look.token.kind == TOK_NAME) {
    name = format(j, "%s.%s", name, look.token.text);
    lex_next(&look);
  }
  const ThrowableType *type = token_is(&look, "(") ? throwable_type(name) : NULL;
  if (type) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
  }
  return type;
}

#include "error_bases.h"

static const char *error_base(const char *name) {
  size_t low = 0, high = sizeof error_bases / sizeof *error_bases,
         length = strlen(name);
  while (low < high) {
    size_t middle = low + (high - low) / 2;
    int order = strcmp(name, error_bases[middle].name);
    if (!order) {
      return error_bases[middle].base;
    }
    *(order < 0 ? &high : &low) = order < 0 ? middle : middle + 1;
  }
  return !strcmp(name, "Exception") || !strcmp(name, "Error") ? "Throwable"
         : !strcmp(name, "RuntimeException")                  ? "Exception"
         : length > 5 && !strcmp(name + length - 5, "Error")  ? "Error"
                                                              : "RuntimeException";
}

static int error_extends(const char *name, const char *type) {
  while (strcmp(name, type) && strcmp(name, "Throwable")) {
    name = error_base(name);
  }
  return !strcmp(name, type);
}

/* The classes of errors that the catch clauses of this source must tell apart. The
 * others extend RuntimeException or Error, as their names tell. */
static void emit_error_bases(Java *j) {
  Name *kept = NULL;
  for (size_t i = 0; i < sizeof error_bases / sizeof *error_bases; i++) {
    const char *name = error_bases[i].name;
    const char *usual =
        !strcmp(name + strlen(name) - 5, "Error") ? "Error" : "RuntimeException";
    for (Name *caught = j->caught_types; caught; caught = caught->next) {
      if (error_extends(name, caught->name) !=
          (!strcmp(name, caught->name) || error_extends(usual, caught->name))) {
        for (; strcmp(name, "Throwable"); name = error_base(name)) {
          if (!strstr(" RuntimeException Exception Error ", format(j, " %s ", name)) &&
              !lookup(kept, name)) {
            declare(j, &kept, name, error_base(name), 0);
          }
        }
        break;
      }
    }
  }
  const char *table = "RuntimeException:'Exception',Exception:'Throwable',"
                      "Error:'Throwable'";
  for (; kept; kept = kept->next) {
    table = format(j, "%s,%s:'%s'", table, kept->name, kept->type);
  }
  wrap(j, 0, format(j, "const $errorBase:{[name:string]:string}={%s}; ", table), "");
}

/* Java constructors carry a binary class name, C99 bindings throw named
 * records, and generated Error instances carry a simple type as their tag. */
static const char catch_support[] =
    "function $javaCatches(e:any,type:string):boolean{"
    "let n:string=typeof e.baseName==='string'?e.baseName:$errorName(e);"
    "while(n!==type){if(n==='Throwable')return false;"
    "const up=$errorBase[n];"
    "n=up!==undefined?up:n.endsWith('Error')?'Error':'RuntimeException';}"
    "return true;} ";

static void construct_throwable(Java *j, const ThrowableType *type) {
  const char *binary = sdk_type_info(j, type->name)->binary;
  size_t start = j->length;
  expect(j, "(");
  unsigned signature = 1;
  if (!token_is(&j->l, ")")) {
    const char *first = operation(j, 2);
    if (take(j, ",")) {
      signature = 8;
      write_word(j, ",");
      expression(j, NULL);
    } else {
      int direct;
      signature = !strcmp(first, "$caught") || throwable_named(j, first) ||
                          throwable_base(j, class_of(j, first), &direct) ||
                          !(type->signatures & 2)
                      ? 4
                      : 2;
      if (!strcmp(binary, "java.lang.AssertionError")) {
        if (!strcmp(first, "char")) {
          wrap(j, start, "String.fromCharCode(", ")");
        } else if (!strcmp(first, "double") || !strcmp(first, "float")) {
          wrap(j, start, "$builderDecimal(", ")");
        }
      }
    }
  }
  expect(j, ")");
  if (!(type->signatures & signature)) {
    error(j, "unsupported JDK throwable constructor");
  }
  if (type->signatures & DETAIL) {
    wrap(j, start,
         format(j, "new $DetailError('%s'%s", binary, signature == 1 ? "" : ","), ")");
  } else if (signature == 4) {
    wrap(j, start, format(j, "$withCause('%s',", binary), ",$errorText)");
  } else {
    wrap(j, start, format(j, "new $JavaThrowable('%s',", binary),
         signature == 1   ? "null,null,false)"
         : signature == 2 ? ",null,false)"
                          : ")");
  }
}

/* The test whether ERROR is of the class of errors with the simple name TYPE. */
static const char *error_test(Java *j, const char *error, const char *type) {
  j->typed_catches = 1;
  if (!lookup(j->caught_types, type)) {
    declare(j, &j->caught_types, type, NULL, 0);
  }
  return format(j, "$javaCatches(%s, '%s')", error, type);
}
