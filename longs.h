/* ---- Arithmetic of long ----
 * A long is a number, exact up to 2 to the power of 53 and for what has few digits.
 * A result that a number cannot hold is an error, never another number. */

static const char long_support[] =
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

/* Rewrites LEFT op RIGHT, whose operator is at MIDDLE. Returns whether it did. */
static int long_operation(Java *j, size_t start, size_t middle, const char *op,
                          const char *left, const char *right) {
  int wide = !strcmp(left, "long"), other = !strcmp(right, "long");
  if (!(wide || other) || !(wide || integral(left)) || !(other || integral(right)) ||
      (!wide && op[1]) || !strcmp(op, "+") || !strcmp(op, "-")) {
    return 0;
  }
  const char *name = *op == '*'   ? "$longMul("
                     : *op == '/' ? "$longDiv("
                     : *op == '%' ? "$longRem("
                     : op[1]      ? "$longShift("
                                  : "$longBits(";
  j->longs = 1;
  memset(j->buffer + middle, ' ', strlen(op));
  j->buffer[middle] = ',';
  if (strchr("*/%", *op) == NULL) {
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
  wrap(j, start, format(j, "(%s =", name), ")");
  if (!before) {
    wrap(j, start, "(", format(j, "%c 1)", *op == '+' ? '-' : '+'));
  }
}
