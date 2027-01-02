#include "character.h"

/* Resolve java.lang only in unshadowed scopes, keeping Java overload types
 * available until after primitive and reference arguments have been read. */
static const char *java_text_call(Java *j) {
  if (j->l.token.kind != TOK_NAME) {
    return NULL;
  }
  Lexer look = j->l;
  int make = token_take(&look, "new");
  const char *op = NULL;
  if (make) {
    if (token_take(&look, "java")) {
      if (!token_take(&look, ".") || !token_take(&look, "lang") ||
          !token_take(&look, ".")) {
        return NULL;
      }
    } else if (lookup(j->declared_types, "String")) {
      return NULL;
    }
    if (!token_take(&look, "String") || !token_is(&look, "(")) {
      return NULL;
    }
    op = "new";
  }
  const char *classes[] = {"java.lang.Character", "java.lang.String",
                           "java.lang.CharSequence", NULL};
  int i = 0;
  if (!make) {
    for (; classes[i]; i++) {
      op = sdk_call(j, classes[i], &look);
      if (!op) {
        op = sdk_call(j, classes[i] + 10, &look);
      }
      if (op) {
        break;
      }
    }
    if (!op) {
      return NULL;
    }
  }
  if (!make && i == 0) {
    static const char *names[] = {"charCount",
                                  "codePointAt",
                                  "codePointBefore",
                                  "codePointCount",
                                  "offsetByCodePoints",
                                  "highSurrogate",
                                  "lowSurrogate",
                                  "isBmpCodePoint",
                                  "isHighSurrogate",
                                  "isLowSurrogate",
                                  "isISOControl",
                                  "isSpace",
                                  "isSpaceChar",
                                  "isSupplementaryCodePoint",
                                  "isSurrogate",
                                  "isSurrogatePair",
                                  "isValidCodePoint",
                                  "isWhitespace",
                                  "toChars",
                                  "toCodePoint",
                                  "forDigit",
                                  NULL};
    int n = 0;
    while (names[n] && strcmp(op, names[n])) {
      n++;
    }
    if (!names[n]) {
      return character_call(j, op, look);
    }
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    write_word(j, "$characterOp");
    int count = argument_list(j, format(j, "'%s'", op));
    if (!strncmp(op, "is", 2)) {
      return "boolean";
    }
    if (!strcmp(op, "toChars") && count == 1) {
      return "char[]";
    }
    if (!strcmp(op, "highSurrogate") || !strcmp(op, "lowSurrogate") ||
        !strcmp(op, "forDigit")) {
      return "char";
    }
    return "int";
  }
  if (i == 2 && strcmp(op, "compare")) {
    return NULL;
  }
  if (!make && i == 1 && !strcmp(op, "format")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    return format_call(j);
  }
  if (!make && i == 1 && strcmp(op, "copyValueOf") && strcmp(op, "valueOf") &&
      strcmp(op, "join")) {
    return NULL;
  }
  while (j->l.token.start < look.token.start) {
    next(j);
  }
  expect(j, "(");
  write_word(j, format(j, "$stringFactory('%s'", op));
  const char *first = "";
  int count = 0;
  if (!token_is(&j->l, ")")) {
    do {
      write_word(j, ",");
      size_t start = j->length;
      const char *type = operation(j, 2);
      if (!strcmp(op, "valueOf") && unboxed_kind(j, type)) {
        type = number_text(j, start, type) ? "String" : type;
      }
      if (!count) {
        first = type;
      }
      count++;
    } while (take(j, ","));
  }
  expect(j, ")");
  write_word(j, format(j, ",'%s')", first));
  return i == 2 ? "int" : "String";
}

static const char *java_text_method(Java *j, size_t start, const char *name,
                                    int sequence) {
  if (!sequence && !strcmp(name, "formatted") && token_is(&j->l, "(")) {
    const char *type = declare_qualified(j, "java.util.FormatText", "FormatText");
    Name *made = type ? find_member(j, type, "$of", 1) : NULL;
    if (!made) {
      error(j, "the SDK has no java.util.FormatText");
    }
    wrap(j, start, format(j, "%s.$of(", type), ").");
    typed_call(j, made->type, "$with", NULL);
    return "String";
  }
  if (!sequence && (!strcmp(name, "matches") || !strcmp(name, "split") ||
                    !strcmp(name, "splitWithDelimiters") ||
                    !strcmp(name, "replaceAll") || !strcmp(name, "replaceFirst"))) {
    j->scan = 1;
    wrap(j, start, format(j, "$stringRegex('%s',", name), "");
    expect(j, "(");
    write_word(j, ",");
    expression(j, "String");
    int second = take(j, ",");
    if (second) {
      write_word(j, ",");
      expression(j, !strncmp(name, "split", 5) ? "int" : "String");
    }
    if ((second && !strcmp(name, "matches")) ||
        (!second && strcmp(name, "matches") && strcmp(name, "split"))) {
      error(j, "wrong argument count for String regular expression");
    }
    expect(j, ")");
    write_word(j, ")");
    return !strcmp(name, "matches")     ? "boolean"
           : !strncmp(name, "split", 5) ? "String[]"
                                        : "String";
  }

  /* The first ones are functions of texts.ts, and a CharSequence has only the last. */
  enum { DIRECT = 25, SEQUENCE = 3 };

  static const struct {
    const char *name, *type;
  } ops[] = {{"equals", "boolean"},
             {"equalsIgnoreCase", "boolean"},
             {"contentEquals", "boolean"},
             {"compareTo", "int"},
             {"compareToIgnoreCase", "int"},
             {"contains", "boolean"},
             {"startsWith", "boolean"},
             {"endsWith", "boolean"},
             {"indexOf", "int"},
             {"lastIndexOf", "int"},
             {"replace", "String"},
             {"substring", "String"},
             {"concat", "String"},
             {"repeat", "String"},
             {"toCharArray", "char[]"},
             {"hashCode", "int"},
             {"trim", "String"},
             {"strip", "String"},
             {"stripLeading", "String"},
             {"stripTrailing", "String"},
             {"isBlank", "boolean"},
             {"toUpperCase", "String"},
             {"toLowerCase", "String"},
             {"isEmpty", "boolean"},
             {"subSequence", "CharSequence"},
             {"codePointAt", "int"},
             {"codePointBefore", "int"},
             {"codePointCount", "int"},
             {"offsetByCodePoints", "int"},
             {"getChars", "void"},
             {"getBytes", "byte[]"},
             {"regionMatches", "boolean"},
             {"indent", "String"},
             {"stripIndent", "String"},
             {"translateEscapes", "String"},
             {"transform", ""},
             {"intern", "String"},
             {"lines", "java.util.stream.Stream"},
             {"isEmpty", "boolean"},
             {"chars", "java.util.stream.IntStream"},
             {"codePoints", "java.util.stream.IntStream"}};

  const int count = sizeof ops / sizeof *ops;

  int i = sequence ? count - SEQUENCE : 0;
  while (i < count && strcmp(ops[i].name, name)) {
    i++;
  }
  if (i == count || !token_is(&j->l, "(")) {
    return NULL;
  }
  if (i < DIRECT) {
    next(j);
    if (!strcmp(name, "isEmpty")) {
      expect(j, ")");
      wrap(j, start, "(", ".length === 0)");
      return ops[i].type;
    }
    while (!token_is(&j->l, ")")) {
      write_word(j, ",");
      expression(j, NULL);
      take(j, ",");
    }
    expect(j, ")");
    if (!lookup(j->texts, name)) {
      declare(j, &j->texts, name, NULL, 0);
    }
    wrap(j, start, format(j, "$text_%s(", name), ")");
    return ops[i].type;
  }
  wrap(j, start, format(j, "$stringOp('%s',", name), "");
  expect(j, "(");
  if (!token_is(&j->l, ")")) {
    do {
      write_word(j, ",");
      expression(j, NULL);
    } while (take(j, ","));
  }
  expect(j, ")");
  write_word(j, ")");
  return ops[i].type;
}
