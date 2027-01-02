/* One argument of a static method of Integer and the like, as a plain value. */
static void plain_argument(Java *j, int real) {
  size_t start = j->length;
  const char *kind = operation(j, 2);
  if (holds_box(j, kind)) {
    kind = unbox(j, start, kind);
  }
  if (real && !strcmp(kind, "long")) {
    convert(j, start, "double", kind);
  }
}

/* Keep Java primitive wrapper identity separate from JavaScript's Number
 * coercion. Only resolve known java.lang calls when no source name shadows it. */
static const char *wrapper_call(Java *j) {
  Lexer look = j->l;
  int make = token_take(&look, "new");
  if (look.token.kind != TOK_NAME) {
    return NULL;
  }
  int qualified = token_take(&look, "java");
  if (qualified && (!token_take(&look, ".") || !token_take(&look, "lang") ||
                    !token_take(&look, ".") || lookup(j->locals, "java"))) {
    return NULL;
  }
  const char *name = look.token.text;
  static const char *types[] = {"Integer", "Long",   "Byte",      "Short", "Boolean",
                                "Float",   "Double", "Character", NULL};
  int i = 0;
  while (types[i] && strcmp(name, types[i])) {
    i++;
  }
  if (!types[i]) {
    return NULL;
  }
  if (!qualified) {
    Name *t = lookup(j->declared_types, name);
    if (lookup(j->locals, name) || lookup(j->members, name) ||
        (t && (!t->type || strcmp(t->type, format(j, "java.lang.%s", name))))) {
      return NULL;
    }
  }
  lex_next(&look);
  const char *op = "new";
  if (!make) {
    if (!token_take(&look, ".") || look.token.kind != TOK_NAME) {
      return NULL;
    }
    op = look.token.text;
    lex_next(&look);
    static const char *ops[] = {"compare",
                                "compareUnsigned",
                                "decode",
                                "divideUnsigned",
                                "remainderUnsigned",
                                "compress",
                                "expand",
                                "bitCount",
                                "numberOfLeadingZeros",
                                "numberOfTrailingZeros",
                                "signum",
                                "reverse",
                                "reverseBytes",
                                "rotateLeft",
                                "rotateRight",
                                "highestOneBit",
                                "lowestOneBit",
                                "sum",
                                "max",
                                "min",
                                "parseInt",
                                "parseLong",
                                "parseByte",
                                "parseShort",
                                "parseBoolean",
                                "parseUnsignedInt",
                                "parseUnsignedLong",
                                "parseFloat",
                                "parseDouble",
                                "isNaN",
                                "isFinite",
                                "isInfinite",
                                "valueOf",
                                "toString",
                                "toBinaryString",
                                "toOctalString",
                                "toHexString",
                                "toUnsignedString",
                                "toUnsignedInt",
                                "toUnsignedLong",
                                "logicalAnd",
                                "logicalOr",
                                "logicalXor",
                                "hashCode",
                                NULL};
    int k = 0;
    while (ops[k] && strcmp(op, ops[k])) {
      k++;
    }
    if (!ops[k]) {
      return NULL;
    }
  }
  if (!token_is(&look, "(")) {
    return NULL;
  }
  while (j->l.token.start < look.token.start) {
    next(j);
  }
  use_wrappers(j);
  int real = i == 5 || i == 6;
  if (!strcmp(op, "compare") && strcmp(name, "Boolean")) {
    /* Comparators call these most. */
    write_word(j, real     ? format(j, "$boxCompare('%s',", name)
                  : i == 0 ? "$compareWhole("
                  : i == 1 ? "$compareLong("
                           : "((");
    expect(j, "(");
    plain_argument(j, real);
    expect(j, ",");
    write_word(j, real || i < 2 ? "," : ") - (");
    plain_argument(j, real);
    expect(j, ")");
    write_word(j, real || i < 2 ? ")" : "))");
    return "int";
  }
  int big = (i == 1 || !strcmp(op, "toUnsignedLong")) && big_longs(j);
  if (i == 1 && big) {
    j->long_calls = 1;
    write_word(j, format(j, "$longCall('%s'", op));
  } else {
    write_word(j, format(j, "$wrapper('%s','%s'", name, op));
  }
  expect(j, "(");
  for (int more = !token_is(&j->l, ")"); more; more = take(j, ",")) {
    write_word(j, ",");
    plain_argument(j, real);
  }
  expect(j, ")");
  write_word(j, ")");
  if (make || !strcmp(op, "valueOf") || !strcmp(op, "decode")) {
    return make && !object_kind(j, name) ? format(j, "$PrimitiveBox<%s>", name) : name;
  }
  if (strstr(op, "String")) {
    return "String";
  }
  if (i == 4 && strcmp(op, "compare") && strcmp(op, "hashCode")) {
    return "boolean";
  }
  if (!strncmp(op, "is", 2)) {
    return "boolean";
  }
  if ((i == 5 || i == 6) && strcmp(op, "compare") && strcmp(op, "hashCode")) {
    return i == 5 ? "float" : "double";
  }
  if (big) {
    static const char *const counts[] = {"compare",
                                         "compareUnsigned",
                                         "hashCode",
                                         "signum",
                                         "bitCount",
                                         "numberOfLeadingZeros",
                                         "numberOfTrailingZeros"};
    for (size_t n = 0; n < sizeof counts / sizeof *counts; n++) {
      if (!strcmp(op, counts[n])) {
        return "int";
      }
    }
    return "long";
  }
  return i == 1 || !strcmp(op, "toUnsignedLong") ? "long" : "int";
}

/* Integer.MAX_VALUE and its like. A program that names those of Long has big longs. */
static const char *wrapper_constant(Java *j) {
  static const char *const constants[][4] = {
      {"Integer", "MAX_VALUE", "2147483647", "int"},
      {"Integer", "MIN_VALUE", "(-2147483648)", "int"},
      {"Integer", "SIZE", "32", "int"},
      {"Integer", "BYTES", "4", "int"},
      {"Long", "MAX_VALUE", "9223372036854775807n", "long"},
      {"Long", "MIN_VALUE", "(-9223372036854775808n)", "long"},
      {"Long", "SIZE", "64", "int"},
      {"Long", "BYTES", "8", "int"},
      {"Short", "MAX_VALUE", "32767", "short"},
      {"Short", "MIN_VALUE", "(-32768)", "short"},
      {"Short", "SIZE", "16", "int"},
      {"Short", "BYTES", "2", "int"},
      {"Byte", "MAX_VALUE", "127", "byte"},
      {"Byte", "MIN_VALUE", "(-128)", "byte"},
      {"Byte", "SIZE", "8", "int"},
      {"Byte", "BYTES", "1", "int"},
      {"Character", "MAX_VALUE", "65535", "char"},
      {"Character", "MIN_VALUE", "0", "char"},
      {"Float", "MAX_VALUE", "3.4028234663852886e38", "float"},
      {"Float", "MIN_VALUE", "1.401298464324817e-45", "float"},
      {"Float", "MIN_NORMAL", "1.1754943508222875e-38", "float"},
      {"Float", "POSITIVE_INFINITY", "Infinity", "float"},
      {"Float", "NEGATIVE_INFINITY", "(-Infinity)", "float"},
      {"Float", "NaN", "NaN", "float"},
      {"Float", "SIZE", "32", "int"},
      {"Float", "BYTES", "4", "int"},
      {"Double", "MAX_VALUE", "1.7976931348623157e308", "double"},
      {"Double", "MIN_VALUE", "5e-324", "double"},
      {"Double", "MIN_NORMAL", "2.2250738585072014e-308", "double"},
      {"Double", "POSITIVE_INFINITY", "Infinity", "double"},
      {"Double", "NEGATIVE_INFINITY", "(-Infinity)", "double"},
      {"Double", "NaN", "NaN", "double"},
      {"Double", "SIZE", "64", "int"},
      {"Double", "BYTES", "8", "int"},
      {"Boolean", "TRUE", "true", "Boolean"},
      {"Boolean", "FALSE", "false", "Boolean"}};
  Lexer look = j->l;
  const char *class = look.token.text;
  if (look.token.kind != TOK_NAME || !unboxed_kind(j, class) ||
      lookup(j->locals, class) || lookup(j->members, class)) {
    return NULL;
  }
  lex_next(&look);
  if (!token_take(&look, ".")) {
    return NULL;
  }
  for (size_t i = 0; i < sizeof constants / sizeof *constants; i++) {
    if (!strcmp(class, constants[i][0]) && token_is(&look, constants[i][1])) {
      next(j);
      next(j);
      next(j);
      j->boxes |= !strcmp(class, "Boolean");
      const char *value = constants[i][2];
      size_t digits = strlen(value) - 1;
      /* A library class may compare with it in a program that never sees the number. */
      int whole = value[digits] == 'n' && !big_longs(j);
      write_word(j, whole ? piece(j, value, digits) : value);
      return constants[i][3];
    }
  }
  return NULL;
}
