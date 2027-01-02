static const char *java_bit_call(Java *j) {
  if (!token_is(&j->l, "java") && !token_is(&j->l, "Float") &&
      !token_is(&j->l, "Double")) {
    return NULL;
  }
  Lexer look;
  for (int f = 0; f < 2; f++) {
    const char *name = f ? "Float" : "Double";
    const char *op = sdk_call(j, format(j, "java.lang.%s", name), &look);
    if (!op && token_is(&j->l, name) && !lookup(j->declared_types, name)) {
      op = sdk_call(j, name, &look);
    }
    if (!op) {
      continue;
    }
    const char *kind = NULL;
    if (!strcmp(op, "toHexString")) {
      kind = "String";
    } else if (f) {
      if (!strcmp(op, "floatToIntBits") || !strcmp(op, "floatToRawIntBits")) {
        kind = "int";
      }
      if (!strcmp(op, "intBitsToFloat") || !strcmp(op, "float16ToFloat")) {
        kind = "float";
      }
      if (!strcmp(op, "floatToFloat16")) {
        kind = "short";
      }
    } else {
      if (!strcmp(op, "doubleToLongBits") || !strcmp(op, "doubleToRawLongBits")) {
        kind = "long";
      }
      if (!strcmp(op, "longBitsToDouble")) {
        kind = "double";
      }
    }
    if (!kind) {
      return NULL;
    }
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    int hex = !strcmp(kind, "String");
    const char *function = hex                               ? "$mathHex("
                           : !strcmp(op, "floatToIntBits")   ? "$floatBits("
                           : !strcmp(op, "floatToFloat16")   ? "$halfBits("
                           : !strcmp(op, "float16ToFloat")   ? "$halfFloat("
                           : !strcmp(op, "longBitsToDouble") ? "$bitsDouble("
                                                             : "$doubleBits(";
    if (!strcmp(op, "floatToRawIntBits")) {
      j->numeric |= 8;
      function = "$floatRawBits(";
    } else if (!strcmp(op, "intBitsToFloat")) {
      j->numeric |= 16;
      function = "$bitsFloat(";
    }
    j->math_calls |= !strcmp(kind, "long") || !strcmp(op, "longBitsToDouble");
    write_word(j, function);
    expect(j, "(");
    expression(j, !strcmp(op, "longBitsToDouble") ? "long"
                  : !strcmp(op, "intBitsToFloat") ? "int"
                  : !strcmp(op, "float16ToFloat") ? NULL
                  : f                             ? "float"
                                                  : "double");
    expect(j, ")");
    write_word(j, hex                               ? f ? ",32)" : ",64)"
                  : !strcmp(op, "doubleToLongBits") ? ",false)"
                  : !strcmp(kind, "long")           ? ",true)"
                                                    : ")");
    return kind;
  }
  return NULL;
}

/* Writes METHOD before the arguments from AT on. BITS tells a float from a double. */
static void write_math(Java *j, size_t at, const char *method, const char *kind,
                       const char *bits) {
  /* What surrounds the arguments. A capital B stands for the bits. */
  static const struct {
    const char *name, *before, *after;
  } forms[] = {
      {"absExact", "$mathAbsExact(", ")"},
      {"incrementExact", "$mathAddExact(1,", ")"},
      {"decrementExact", "$mathAddExact(-1,", ")"},
      {"negateExact", "$mathSubtractExact(0,", ")"},
      {"addExact", "$mathAddExact(", ")"},
      {"subtractExact", "$mathSubtractExact(", ")"},
      {"multiplyExact", "$mathMultiplyExact(", ")"},
      {"divideExact", "$mathDivideExact(", ")"},
      {"floorDiv", "$mathFloorDiv(", ")"},
      {"floorMod", "$mathFloorMod(", ")"},
      {"ceilDiv", "$mathCeilDiv(", ")"},
      {"ceilMod", "$mathCeilMod(", ")"},
      {"floorDivExact", "$mathFloorDivExact(", ")"},
      {"ceilDivExact", "$mathCeilDivExact(", ")"},
      {"toIntExact", "$mathChecked(", ")"},
      {"rint", "$mathRint(", ")"},
      {"toDegrees", "((", ") * 57.29577951308232)"},
      {"toRadians", "((", ") * 0.017453292519943295)"},
      {"IEEEremainder", "$mathRemainder(", ")"},
      {"signum", "Math.sign(", ")"},
      {"copySign", "$mathCopySign(", ")"},
      {"scalb", "$mathScalb(", ")"},
      {"getExponent", "$mathExponent(", ",B)"},
      {"ulp", "$mathUlp(", ",B)"},
      {"nextUp", "$mathNext(", ",Infinity,B)"},
      {"nextDown", "$mathNext(", ",-Infinity,B)"},
      {"nextAfter", "$mathNext(", ",B)"},
  };

  const char *before = format(j, "Math.%s(", method), *after = ")";
  int whole = !strcmp(kind, "int");
  if (!strcmp(method, "abs") && whole) {
    before = "(Math.abs(";
    after = ") | 0)";
  } else if (!strcmp(method, "clamp")) {
    before = whole ? "$mathClamp(" : "$mathClampReal(";
    after = whole ? ")" : ",B)";
  } else if (!strcmp(method, "round")) {
    before = whole          ? "$mathRound("
             : big_longs(j) ? "$toLong(Math.round("
                            : "$mathRoundLong(";
    after = !whole && big_longs(j) ? "))" : ")";
    j->longs |= !whole;
  }
  for (size_t i = 0; i < sizeof forms / sizeof *forms; i++) {
    if (!strcmp(method, forms[i].name)) {
      before = forms[i].before;
      after = forms[i].after;
    }
  }
  const char *mark = strchr(after, 'B');
  wrap(j, at, before,
       mark ? format(j, "%.*s%s%s", (int)(mark - after), after, bits, mark + 1)
            : after);
}

/* Numeric overloads are selected from the promoted Java operands. Keep each
 * argument in the emitted expression exactly once, including nested calls. */
static const char *java_math_call(Java *j) {
  const char *bits = java_bit_call(j);
  if (bits) {
    return bits;
  }
  if (!token_is(&j->l, "Math") && !token_is(&j->l, "StrictMath") &&
      !token_is(&j->l, "java")) {
    return NULL;
  }
  Lexer look;
  const char *method = sdk_call(j, "java.lang.Math", &look);
  if (!method) {
    method = sdk_call(j, "java.lang.StrictMath", &look);
  }
  if (!method && !token_is(&j->l, "java") &&
      !lookup(j->declared_types, j->l.token.text)) {
    method = sdk_call(j, j->l.token.text, &look);
  }
  if (!method) {
    return NULL;
  }

  /* d = double, f = float or double, n = numeric, i = checked integer. */
  static const struct {
    const char *name;
    char result;
    int arity;
  } calls[] = {
      {"abs", 'n', 1},
      {"min", 'n', 2},
      {"max", 'n', 2},
      {"clamp", 'n', 3},
      {"absExact", 'i', 1},
      {"incrementExact", 'i', 1},
      {"decrementExact", 'i', 1},
      {"negateExact", 'i', 1},
      {"addExact", 'i', 2},
      {"subtractExact", 'i', 2},
      {"multiplyExact", 'i', 2},
      {"divideExact", 'i', 2},
      {"floorDiv", 'i', 2},
      {"floorMod", 'i', 2},
      {"ceilDiv", 'i', 2},
      {"ceilMod", 'i', 2},
      {"floorDivExact", 'i', 2},
      {"ceilDivExact", 'i', 2},
      {"toIntExact", 'i', 1},
      {"multiplyHigh", 'h', 2},
      {"unsignedMultiplyHigh", 'h', 2},
      {"multiplyFull", 'l', 2},
      {"floor", 'd', 1},
      {"ceil", 'd', 1},
      {"rint", 'd', 1},
      {"round", 'r', 1},
      {"sqrt", 'd', 1},
      {"cbrt", 'd', 1},
      {"sin", 'd', 1},
      {"cos", 'd', 1},
      {"tan", 'd', 1},
      {"acos", 'd', 1},
      {"asin", 'd', 1},
      {"atan", 'd', 1},
      {"atan2", 'd', 2},
      {"hypot", 'd', 2},
      {"sinh", 'd', 1},
      {"cosh", 'd', 1},
      {"tanh", 'd', 1},
      {"pow", 'd', 2},
      {"exp", 'd', 1},
      {"expm1", 'd', 1},
      {"log", 'd', 1},
      {"log10", 'd', 1},
      {"log1p", 'd', 1},
      {"toDegrees", 'd', 1},
      {"toRadians", 'd', 1},
      {"IEEEremainder", 'd', 2},
      {"signum", 'f', 1},
      {"copySign", 'f', 2},
      {"nextUp", 'f', 1},
      {"nextDown", 'f', 1},
      {"nextAfter", 'f', 2},
      {"getExponent", 'e', 1},
      {"ulp", 'f', 1},
      {"scalb", 'f', 2},
  };

  size_t i = 0, n = sizeof calls / sizeof *calls;
  while (i < n && strcmp(method, calls[i].name)) {
    i++;
  }
  if (i == n) {
    return NULL;
  }
  while (j->l.token.start < look.token.start) {
    next(j);
  }
  expect(j, "(");
  size_t at = j->length;
  size_t starts[3] = {0}, ends[3] = {0};
  int single = 0, wide = 0, longs = 0, rounds = 0;
  for (int k = 0; k < calls[i].arity; k++) {
    if (k) {
      expect(j, ",");
      write_word(j, ",");
    }
    size_t argument = j->length;
    const char *type = operation(j, 2);
    if (holds_box(j, type)) {
      type = unbox(j, argument, type);
    }
    if (!strcmp(type, "long")) {
      longs |= 1 << k;
      starts[k] = argument;
      ends[k] = j->length;
    }
    if (!strcmp(type, "boolean") || !strcmp(type, "String")) {
      error(j, "numeric math argument required");
    }
    if (!strcmp(type, "long") && big_longs(j) && strchr("fedr", calls[i].result)) {
      int exact = calls[i].result == 'd';
      wrap(j, argument, exact ? "Number(" : "$javaF32(Number(", exact ? ")" : "))");
      type = exact ? "double" : "float";
      longs &= ~(1 << k);
    }
    if (integral(type) &&
        (calls[i].result == 'f' || calls[i].result == 'e' || calls[i].result == 'r') &&
        !k && strcmp(method, "copySign")) {
      wrap(j, argument, "$javaF32(", ")");
    }
    rounds |= integral(type) || !strcmp(type, "long");
    if (k == 0 || strcmp(method, "nextAfter")) {
      wide |= !strcmp(type, "double");
      single |= !strcmp(type, "float");
    }
  }
  expect(j, ")");
  char result = calls[i].result;
  /* Beside a float or double a long argument becomes one too. */
  for (int k = 3; result == 'n' && (wide || single) && big_longs(j) && k--;) {
    if (longs >> k & 1) {
      wrap(j, ends[k], ")", "");
      wrap(j, starts[k], "Number(", "");
    }
  }
  if (result == 'h' || (longs && (result == 'i' || result == 'n') && !single && !wide &&
                        strcmp(method, "toIntExact"))) {
    if (wide || single) {
      error(j, "integer math argument required");
    }
    j->math_calls = 1;
    j->numeric |= 3;
    wrap(j, at, format(j, "$mathLong('%s',", method), ")");
    if ((!(longs & 2) && (!strcmp(method, "floorMod") || !strcmp(method, "ceilMod"))) ||
        (!(longs & 6) && !strcmp(method, "clamp"))) {
      return "int";
    }
    return "long";
  }
  if (result == 'l') {
    if (wide || single) {
      error(j, "integer math argument required");
    }
    wrap(j, at, "((a:number,b:number)=>BigInt(a)*BigInt(b))(", ")");
    if (big_longs(j)) {
      j->longs = 1;
      wrap(j, at, "$longResult(", ")");
      return "long";
    }
    return "bigint";
  }
  int fp = wide || single;
  if (result == 'i' && fp) {
    error(j, "integer math argument required");
  }
  /* Unary operations with float and double overloads widen integral arguments to
   * float. For nextAfter only the starting value selects the overload. */
  int f = !wide && (single || result == 'f' || result == 'e' || result == 'r');
  const char *kind = result == 'i' || result == 'e' || (result == 'n' && !fp) ? "int"
                     : result == 'r' && !f                                    ? "long"
                     : result == 'r'                                          ? "int"
                     : result == 'd' || !f                                    ? "double"
                                                                              : "float";
  write_math(j, at, method, kind, f ? "32" : "64");
  if (f && !strcmp(kind, "float") && (rounds || !strcmp(method, "scalb"))) {
    j->numeric |= 1;
    wrap(j, at, "$javaF32(", ")");
  }
  return kind;
}

/* Keep quotient adjustments and high products exact. Only convert back to
 * the frontend numeric representation after checking both ranges. */
static const char math_support[] =
    "function $exactLong(v:bigint):any{ "
    " if(v< -9223372036854775808n||v>9223372036854775807n)throw new "
    "Error('ArithmeticException: long overflow'); "
    " return $longResult(v); "
    "} "
    "function $mathLong(op:string,x:any,y:any=0,z:any=0):any{ "
    " x=$longFrom(x);y=$longFrom(y);z=$longFrom(z); "
    " if(op==='abs')return x<0?$longOf(-BigInt(x)):x; "
    " if(op==='absExact')return x<0?$exactLong(-BigInt(x)):x; "
    " if(op==='clamp'){if(y>z)throw new Error('IllegalArgumentException');return "
    "x<y?y:x>z?z:x;} "
    " if(op==='max')return x>y?x:y;if(op==='min')return x<y?x:y; "
    " const a=BigInt(x),b=BigInt(y); "
    " if(op==='multiplyHigh')return $exactLong((a*b)>>64n); "
    " if(op==='unsignedMultiplyHigh'){const mask=18446744073709551615n;const "
    "h=((a&mask)*(b&mask))>>64n;return "
    "$exactLong(h>9223372036854775807n?h-18446744073709551616n:h);} "
    " if(op==='negateExact')return $exactLong(-a); "
    " if(op==='incrementExact')return $exactLong(a+1n); "
    " if(op==='decrementExact')return $exactLong(a-1n); "
    " if(op==='multiplyExact')return $exactLong(a*b); "
    " if(op==='addExact')return $exactLong(a+b); "
    " if(op==='subtractExact')return $exactLong(a-b); "
    " if(b===0n)throw new Error('ArithmeticException'); "
    " const q=a/b,r=a%b;if(op==='divideExact'||r===0n)return "
    "op.endsWith('Mod')?0:$exactLong(q); "
    " const "
    "adjust=op.startsWith('ceil')?((a<0n)===(b<0n)?1n:0n):((a<0n)!==(b<0n)?-1n:0n); "
    " return $exactLong(op.endsWith('Mod')?r-adjust*b:q+adjust); "
    "} "
    "const $both=new DataView(new ArrayBuffer(8)); "
    "function $bitsDouble(x:any):number{ "
    " $both.setBigInt64(0,BigInt($longFrom(x)));return $both.getFloat64(0);} "
    "function $doubleBits(x:number,raw:boolean):any{ "
    " $both.setFloat64(0,x);return $exactLong(x!==x&&!raw?9221120237041090560n:"
    "$both.getBigInt64(0));} ";
