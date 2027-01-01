/* ---- Arithmetic of long ----
 * A long is a number, exact up to 2 to the power of 53 and for what has few digits.
 * A result that a number cannot hold is an error, never another number.
 *
 * A program that shows signs of needing all 64 bits, such as a large literal or a
 * product of long values, has big longs instead: a value that a number cannot hold is a
 * big integer. This costs more, so the other programs keep their numbers. */

static const char long_support[] =
    "type $LongValue=number;"
    "function $longJoin(high:number,low:number):number{"
    "return $longFrom(high*4294967296+low);} "
    "function $longHigh(v:number):number{return Math.floor(v/4294967296);} "
    "function $longLow(v:number):number{return v>>>0;} "
    "function $longFrom(v:any):number{if(!Number.isSafeInteger(v))"
    "throw new Error('long outside exact numeric range');return v;} "
    "function $longResult(v:bigint):number{return $longFrom(Number(v));} "
    "function $longAdd(a:number,b:number):number{return $longFrom(a+b);} "
    "function $longOf(r:bigint):number{const b=BigInt.asIntN(64,r);const n=Number(b);"
    "if(BigInt(n)!==b)throw new Error('long outside exact numeric range');return n;} "
    "function $toLong(a:number):number{if(a!==a)return 0;const n=Math.trunc(a)+0;"
    "if(!Number.isSafeInteger(n)&&BigInt(n)!==BigInt.asIntN(64,BigInt(n)))"
    "throw new Error('long outside exact numeric range');return n;} "
    "function $longMul(a:number,b:number):number{const r=a*b;"
    "return Number.isSafeInteger(r)?r:$longOf(BigInt(a)*BigInt(b));} "
    "function $longDiv(a:number,b:number):number{"
    "if(b===0)throw new Error('ArithmeticException');return Math.trunc(a/b)+0;} "
    "function $longRem(a:number,b:number):number{"
    "if(b===0)throw new Error('ArithmeticException');return a%b+0;} "
    "function $longShift(a:number,op:string,n:number):number{n&=63;"
    "if(op==='<<'){const r=a*2**n;if(Math.abs(r)<9223372036854775808)return r;"
    "return $longOf(BigInt(a)<<BigInt(n));}"
    "if(op==='>>'||a>=0)return Math.floor(a/2**n);"
    "return $longOf(BigInt.asUintN(64,BigInt(a))>>BigInt(n));} "
    "function $longBits(a:number,op:string,b:number):number{"
    "const x=Math.floor(a/4294967296),y=Math.floor(b/4294967296);"
    "const h=op==='&'?x&y:op==='|'?x|y:x^y,l=(op==='&'?a&b:op==='|'?a|b:a^b)>>>0;"
    "const r=h*4294967296+l;"
    "if(r-h*4294967296!==l)throw new Error('long outside exact numeric range');"
    "return r;} ";

static const char big_long_support[] =
    "type $LongValue=any;"
    "function $longJoin(high:number,low:number):any{const r=high*4294967296+low;"
    "return Number.isSafeInteger(r)?r:$longOf(BigInt(high)*4294967296n+BigInt(low));} "
    "function $longHigh(v:any):number{return typeof "
    "v==='number'?Math.floor(v/4294967296):"
    "Number(BigInt(v)>>32n);} "
    "function $longLow(v:any):number{return typeof v==='number'?v>>>0:"
    "Number(BigInt.asUintN(32,BigInt(v)));} "
    "function $longStep(a:any,i:number,by:number,after:number):any{"
    "const old=a[i],now=$longAdd(old,by);a[i]=now;return after?now:old;} "
    "function $longResult(v:bigint):any{const n=Number(v);"
    "return Number.isSafeInteger(n)?n:v;} "
    "function $longOf(v:bigint):any{return $longResult(BigInt.asIntN(64,v));} "
    "function $longFrom(v:any):any{return typeof v==='bigint'?$longOf(v):"
    "typeof v!=='number'||Number.isSafeInteger(v)?v:$toLong(v);} "
    "function $toLong(a:number):any{if(a!==a)return 0;"
    "if(a>=9223372036854775807)return 9223372036854775807n;"
    "if(a<=-9223372036854775808)return -9223372036854775808n;"
    "const n=Math.trunc(a)+0;return Number.isSafeInteger(n)?n:BigInt(n);} "
    "function $longInt(a:any):number{"
    "return typeof a==='number'?a|0:Number(BigInt.asIntN(32,BigInt(a)));} "
    "function $longAdd(a:any,b:any):any{if(typeof a==='number'&&typeof b==='number'){"
    "const r=a+b;if(Number.isSafeInteger(r))return r;}"
    "return $longOf(BigInt(a)+BigInt(b));} "
    "function $longSub(a:any,b:any):any{if(typeof a==='number'&&typeof b==='number'){"
    "const r=a-b;if(Number.isSafeInteger(r))return r;}"
    "return $longOf(BigInt(a)-BigInt(b));} "
    "function $longMul(a:any,b:any):any{if(typeof a==='number'&&typeof b==='number'){"
    "const r=a*b;if(Number.isSafeInteger(r))return r+0;}"
    "return $longOf(BigInt(a)*BigInt(b));} "
    "function $longDiv(a:any,b:any):any{if(b===0)throw new "
    "Error('ArithmeticException');if(typeof a==='number'&&typeof b==='number')"
    "return Math.trunc(a/b)+0;return $longOf(BigInt(a)/BigInt(b));} "
    "function $longRem(a:any,b:any):any{if(b===0)throw new "
    "Error('ArithmeticException');if(typeof a==='number'&&typeof b==='number')"
    "return a%b+0;return $longOf(BigInt(a)%BigInt(b));} "
    "function $longShift(a:any,op:string,n:any):any{n=$longInt(n)&63;"
    "if(typeof a==='number'){if(op==='<<'){const r=a*2**n;"
    "if(Number.isSafeInteger(r))return r;}"
    "else if(op==='>>'||a>=0)return Math.floor(a/2**n);}"
    "const v=BigInt(a),by=BigInt(n);return $longOf(op==='<<'?v<<by:"
    "op==='>>'?v>>by:BigInt.asUintN(64,v)>>by);} "
    "function $longBits(a:any,op:string,b:any):any{"
    "if(typeof a==='number'&&typeof b==='number'){"
    "const x=Math.floor(a/4294967296),y=Math.floor(b/4294967296);"
    "const h=op==='&'?x&y:op==='|'?x|y:x^y,l=(op==='&'?a&b:op==='|'?a|b:a^b)>>>0;"
    "return h*4294967296+l;}"
    "const v=BigInt(a),w=BigInt(b);"
    "return $longResult(op==='&'?v&w:op==='|'?v|w:v^w);} ";

/* The static methods of Long for big longs. */
static const char long_call_support[] =
    "function $longParse(s:string,radix:number,unsigned:boolean,decode:boolean):any{"
    "const bad=(why:string=''):never=>{throw new "
    "Error('NumberFormatException: For input string: \"'+s+'\"'+"
    "(why!==''?why:radix===10?'':' under radix '+radix));};"
    "let i=0;const neg=s.charAt(0)==='-';if(neg||s.charAt(0)==='+')i++;"
    "if(decode){if(s.charAt(i)==='#'){radix=16;i++;}"
    "else if(s.charAt(i)==='0'&&i+1<s.length){i++;radix=8;"
    "if(s.charAt(i)==='x'||s.charAt(i)==='X'){radix=16;i++;}}}"
    "if(i===s.length||radix<2||radix>36||neg&&unsigned)bad();"
    "let n=0,big=0n,wide=false;for(;i<s.length;i++){const x=s.charCodeAt(i);"
    "const d=x>=48&&x<=57?x-48:x>=65&&x<=90?x-55:x>=97&&x<=122?x-87:-1;"
    "if(d<0||d>=radix)bad();if(!wide&&n>9007199254740991/"
    "36-1){wide=true;big=BigInt(n);}"
    "if(wide)big=big*BigInt(radix)+BigInt(d);else n=n*radix+d;}"
    "if(!wide)return neg?0-n:n;if(neg)big=-big;"
    "if(big>(unsigned?18446744073709551615n:9223372036854775807n)||"
    "big< -9223372036854775808n)bad();return $longOf(big);} "
    "function $longCall(op:string,...args:any[]):any{const x=args[0],y=args[1];"
    "if(op==='new'||op==='valueOf'||op==='decode'||op.startsWith('parse')){"
    "const part=args.length===4;const v=typeof x==='string'?$longParse("
    "part?x.substring(y,args[2]):x,part?args[3]:args.length===2?y:10,"
    "op.startsWith('parseUnsigned'),op==='decode'):x;"
    "return op.startsWith('parse')?v:new $PrimitiveBox('Long',v);}"
    "if(op==='toString'&&args.length===1)return String(x);"
    "if(op==='compare')return x<y?-1:x>y?1:0;if(op==='hashCode')return "
    "$boxHash('Long',x);if(op==='signum')return x<0?-1:x>0?1:0;"
    "if(op==='max')return x>y?x:y;if(op==='min')return x<y?x:y;"
    "if(op==='sum')return $longAdd(x,y);"
    "const a=BigInt(x),u=BigInt.asUintN(64,a);"
    "if(op.endsWith('String')){const "
    "base=op==='toHexString'?16:op==='toBinaryString'?2:"
    "op==='toOctalString'?8:args.length===2?y:10;"
    "return (op==='toString'?a:u).toString(base<2||base>36?10:base);}"
    "const bits=u.toString(2);"
    "if(op==='bitCount'){let n=0;for(let i=0;i<bits.length;i++)"
    "if(bits.charCodeAt(i)===49)n++;return n;}"
    "if(op==='numberOfLeadingZeros')return u===0n?64:64-bits.length;"
    "if(op==='numberOfTrailingZeros')return u===0n?64:"
    "bits.length-1-bits.lastIndexOf('1');"
    "if(op==='lowestOneBit')return $longOf(a&-a);"
    "if(op==='highestOneBit')return u===0n?0:$longOf(1n<<BigInt(bits.length-1));"
    "if(op==='rotateLeft'||op==='rotateRight'){const "
    "n=BigInt((op==='rotateLeft'?y:-y)&63"
    ");return $longOf(u<<n|u>>(64n-n));}"
    "if(op==='reverse'||op==='reverseBytes'){const step=op==='reverse'?1n:8n;let r=0n;"
    "for(let i=0n;i<64n;i+=step)r=r<<step|(u>>i)&((1n<<step)-1n);return $longOf(r);}"
    "const b=BigInt.asUintN(64,BigInt(y));"
    "if(op==='compareUnsigned')return u<b?-1:u>b?1:0;"
    "if(op==='compress'||op==='expand'){let r=0n,k=0n;for(let i=0n;i<64n;i++)"
    "if((b>>i)&1n){if(op==='compress')r|=((u>>i)&1n)<<k;else r|=((u>>k)&1n)<<i;k++;}"
    "return $longOf(r);}"
    "if(b===0n)throw new Error('ArithmeticException');"
    "return $longOf(op==='divideUnsigned'?u/b:u%b);} ";

static int floating(const char *kind) {
  return !strcmp(kind, "float") || !strcmp(kind, "double");
}

/* Whether the token at L is a long literal that is not followed by more digits. */
static int long_literal(const Lexer *l) {
  Lexer look = *l;
  lex_next(&look);
  return l->token.kind == TOK_NUMBER && look.token.start == l->token.end &&
         (token_is(&look, "L") || token_is(&look, "l"));
}

/* Whether a source needs all 64 bits of a long: a large constant, the bits of a double,
 * random values, or a product, a shift or an exclusive or of a long. */
static int needs_big_longs(Java *j, Source *source) {
  static const char *const names[] = {"nextLong",         "RandomXS128",
                                      "doubleToLongBits", "doubleToRawLongBits",
                                      "longBitsToDouble", "multiplyHigh",
                                      "toUnsignedLong",   "parseUnsignedLong",
                                      "summarizingLong",  "LongSummaryStatistics",
                                      "BigInteger",       "readLong",
                                      "LongBuffer",       "asLongBuffer"},
                           *const members[] = {"MAX_VALUE",      "MIN_VALUE",
                                               "reverse",        "reverseBytes",
                                               "rotateLeft",     "rotateRight",
                                               "highestOneBit",  "toUnsignedString",
                                               "divideUnsigned", "remainderUnsigned",
                                               "expand"},
                           *const operators[] = {"*", "*=", "<<", "<<=", "^", "^="};
  Lexer l = {.source = source, .rules = &java_lexer_rules};
  Name *wide = NULL;
  int before = 0; /* Whether the token before is a long. */
  int bytes = strstr(source->text, "ByteBuffer") != NULL;
  lex_next(&l);
  while (l.token.kind != TOK_END) {
    for (size_t i = 0; l.token.kind == TOK_NAME && i < sizeof names / sizeof *names;
         i++) {
      if (token_is(&l, names[i])) {
        return 1;
      }
    }
    if (bytes && token_is(&l, "getLong")) {
      return 1;
    }
    if (long_literal(&l) && l.token.number > 9007199254740991.0) {
      return 1;
    }
    if (token_is(&l, ".")) { /* random.longs(...) */
      Lexer look = l;
      lex_next(&look);
      if (token_take(&look, "longs") && token_is(&look, "(")) {
        return 1;
      }
    }
    if (token_is(&l, "Long")) {
      Lexer look = l;
      lex_next(&look);
      for (size_t i = 0; token_take(&look, ".") && i < sizeof members / sizeof *members;
           i++) {
        look = l;
        lex_next(&look);
        lex_next(&look);
        if (token_is(&look, members[i])) {
          return 1;
        }
        look = l;
        lex_next(&look);
      }
    }
    for (size_t i = 0; i < sizeof operators / sizeof *operators; i++) {
      if (!token_is(&l, operators[i])) {
        continue;
      }
      Lexer next = l;
      lex_next(&next);
      int after = long_literal(&next) || lookup(wide, next.token.text);
      if ((before && !strpbrk(next.token.text, ".fF")) ||
          (before && next.token.kind != TOK_NUMBER) || after) {
        return 1;
      }
    }
    if (token_is(&l, "long") || token_is(&l, "Long")) {
      Lexer look = l;
      lex_next(&look);
      if (look.token.kind == TOK_NAME) {
        declare(j, &wide, look.token.text, NULL, 0);
      }
    }
    int literal = long_literal(&l);
    before = literal || (l.token.kind == TOK_NAME && lookup(wide, l.token.text));
    lex_next(&l);
    if (literal) {
      lex_next(&l);
    }
  }
  return 0;
}

/* Whether the long values of the program may be big integers. */
static int big_longs(Java *j) {
  if (!j->big_longs) {
    j->big_longs = 1 + program_needs_big_longs(j);
  }
  return j->big_longs == 2;
}

/* Writes the value of a long literal. */
static void long_literal_text(Java *j, const char *text) {
  char digits[72];
  size_t n = 0;
  for (; *text && n < sizeof digits - 1; text++) {
    if (*text != '_') {
      digits[n++] = *text;
    }
  }
  digits[n] = 0;
  int binary = digits[0] == '0' && (digits[1] == 'b' || digits[1] == 'B');
  uint64_t value = strtoull(digits + 2 * binary, NULL, binary ? 2 : 0);
  int64_t wide = (int64_t)value;
  int exact = wide <= 9007199254740991 && wide >= -9007199254740991;
  write_word(j, format(j, wide < 0 ? "(%lld%s)" : "%lld%s", (long long)wide,
                       exact ? "" : "n"));
}

/* Makes the long written from START to END, before more text, a double. Returns how
 * much text it added. */
static size_t long_part_double(Java *j, size_t start, size_t end) {
  wrap(j, end, ")", "");
  wrap(j, start, "Number(", "");
  return strlen("Number()");
}

/* Rewrites LEFT op RIGHT, whose operator is at MIDDLE. Returns whether it did. */
static int long_operation(Java *j, size_t start, size_t middle, const char *op,
                          const char *left, const char *right) {
  int wide = !strcmp(left, "long"), other = !strcmp(right, "long");
  if (!(wide || other) || !(wide || integral(left)) || !(other || integral(right)) ||
      (!wide && op[1]) || (strchr("+-", *op) && !big_longs(j))) {
    return 0;
  }
  const char *name = *op == '+'   ? "$longAdd("
                     : *op == '-' ? "$longSub("
                     : *op == '*' ? "$longMul("
                     : *op == '/' ? "$longDiv("
                     : *op == '%' ? "$longRem("
                     : op[1]      ? "$longShift("
                                  : "$longBits(";
  j->longs = 1;
  memset(j->buffer + middle, ' ', strlen(op));
  j->buffer[middle] = ',';
  if (strchr("+-*/%", *op) == NULL) {
    wrap(j, middle, format(j, ",'%s'", op), "");
  }
  wrap(j, start, name, ")");
  return 1;
}

/* Adds one to the boxed variable written since START, or takes one away. */
static void step_box(Java *j, size_t start, const char *kind, const char *op,
                     int before) {
  const char *name =
      source_text(j->l.source->arena, j->buffer + start, j->length - start);
  const char *plain = unboxed_kind(j, kind);
  j->length = start;
  j->boxes |= 1;
  write_word(j, format(j, "%s ?? $null()", name));
  wrap(j, start, "(", format(j, ") %c 1", *op));
  convert(j, start, plain, !strcmp(plain, "float") ? "double" : "int");
  if (!strcmp(plain, "long") && big_longs(j)) {
    j->length = start;
    j->longs = 1;
    write_word(j, format(j, "$longAdd(%s ?? $null(),%c1)", name, *op));
  }
  wrap(j, start, format(j, "(%s =", name), ")");
  if (!before && !strcmp(plain, "long") && big_longs(j)) {
    wrap(j, start, "$longAdd(", format(j, ",%c1)", *op == '+' ? '-' : '+'));
  } else if (!before) {
    wrap(j, start, "(", format(j, "%c 1)", *op == '+' ? '-' : '+'));
  }
}

/* Whether the value of the step since START is not used: it is a statement. */
static int step_statement(const Java *j, size_t start, int before) {
  Lexer look = j->l;
  if (!before) {
    lex_next(&look);
  }
  while (start && strchr(" \n", j->buffer[start - 1])) {
    start--;
  }
  return token_is(&look, ";") && start && strchr(";{}", j->buffer[start - 1]);
}

/* Steps an element of an array, whose index is written once. */
static int step_element(Java *j, size_t start, const char *kind, int by, int before) {
  size_t at = j->length;
  while (at > start && strchr(" \n", j->buffer[at - 1])) {
    at--;
  }
  if (at == start || j->buffer[at - 1] != ']') {
    return 0;
  }
  size_t end = at - 1;
  for (unsigned depth = 0; at-- > start;) {
    depth += j->buffer[at] == ']';
    depth -= j->buffer[at] == '[';
    if (!depth) {
      break;
    }
  }
  j->buffer[at] = ',';
  j->length = end;
  if (!strcmp(kind, "long")) {
    j->longs = 1;
    wrap(j, start, "$longStep(", format(j, ",%d,%d)", by, before));
    return 1;
  }
  wrap(j, start,
       format(j,
              "((a:number[],i:number):number=>{const old=a[i],now=(old+%d)%s;a[i]=now;"
              "return %s;})(",
              by,
              !strcmp(kind, "byte")    ? "<<24>>24"
              : !strcmp(kind, "short") ? "<<16>>16"
                                       : "&65535",
              before ? "now" : "old"),
       ")");
  return 1;
}

/* A step of the number written since START that stays in the range of its type. The
 * step of a loop counter, of an element of an int array and one whose int value is used
 * stay the plain ones, which are right for all but the largest int. */
static int step_number(Java *j, size_t start, const char *kind, const char *op,
                       int before) {
  int big = !strcmp(kind, "long") && big_longs(j), word = !strcmp(kind, "int");
  if (!big && (!integral(kind) || (word && !step_statement(j, start, before)))) {
    return 0;
  }
  const char *name = piece(j, j->buffer + start, j->length - start);
  if (strpbrk(name, "(){},?:=!&|/%<>~^'\"") || strstr(name, "++") ||
      strstr(name, "--")) {
    return !word && step_element(j, start, kind, *op == '+' ? 1 : -1, before);
  }
  j->length = start;
  j->longs |= big;
  write_word(j, format(j, big ? "$longAdd(%s,%c1)" : "%s %c 1", name, *op));
  if (!big) {
    convert(j, start, kind, "int");
  }
  if (word) {
    wrap(j, start, format(j, "%s =", name), "");
    return 1;
  }
  wrap(j, start, format(j, "(%s =", name), ")");
  if (!before && !step_statement(j, start, before)) {
    write_word(j, format(j, big ? ",%c1" : "%c 1", *op == '+' ? '-' : '+'));
    if (big) {
      wrap(j, start, "$longAdd(", ")");
    } else {
      convert(j, start, kind, "int");
    }
  }
  return 1;
}
