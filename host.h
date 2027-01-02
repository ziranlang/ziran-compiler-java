/* ---- The host ----
 * Classes in library/ that programs use without naming them, and the functions behind
 * their native methods. */

/* The native methods of java.math.BigInteger, on integers of any size. */
static const char integer_support[] =
    "function $native_integerOf(v:any):any{return BigInt(v);} "
    "function $native_integerPlus(a:any,b:any):any{return (a as bigint)+(b as "
    "bigint);} "
    "function $native_integerMinus(a:any,b:any):any{return (a as bigint)-(b as "
    "bigint);} "
    "function $native_integerTimes(a:any,b:any):any{return (a as bigint)*(b as "
    "bigint);} "
    "function $native_integerOver(a:any,b:any):any{return (a as bigint)/(b as "
    "bigint);} "
    "function $native_integerRest(a:any,b:any):any{return (a as bigint)%(b as "
    "bigint);} "
    "function $native_integerPower(a:any,n:number):any{return (a as "
    "bigint)**BigInt(n);} "
    "function $native_integerAnd(a:any,b:any):any{return (a as bigint)&(b as bigint);} "
    "function $native_integerOr(a:any,b:any):any{return (a as bigint)|(b as bigint);} "
    "function $native_integerXor(a:any,b:any):any{return (a as bigint)^(b as bigint);} "
    "function $native_integerShift(a:any,n:number):any{return n<0?(a as bigint)>>"
    "BigInt(-n):(a as bigint)<<BigInt(n);} "
    "function $native_integerLess(a:any,b:any):boolean{return (a as bigint)<(b as "
    "bigint);} "
    "function $native_integerSame(a:any,b:any):boolean{return a===b;} "
    "function $native_integerSign(a:any):number{return (a as bigint)<0n?-1:(a as "
    "bigint)>0n?1:0;} "
    "function $native_integerText(a:any,radix:number):string{return "
    "(a as bigint).toString(radix);} "
    "function $native_integerWord(a:any,i:number):number{return "
    "Number(BigInt.asIntN(32,i===0?a:(a as bigint)>>BigInt(32*i)));} "
    "function $native_integerLong(a:any):any{return $longOf(a);} "
    "function $native_integerDouble(a:any):number{return Number(a);} ";

/* Imports the class NAME, which has its package, as ALIAS, after all files of a group.
 */
static void language_import(Java *j, const char *name, const char *alias) {
  const char *path = library_path(j, name), *simple = strrchr(name, '/') + 1;
  if (!path) {
    error(j, format(j, "the class %s of the Java library is missing", simple));
  }
  JavaFile *file = java_file(j, path);
  write_import(j, format(j, "%s as %s", simple, alias),
               file ? file->leader->file : path, 1);
}

/* The name of the function java_NAME of host.c, files.c, console.c or natives.ts, or of
 * one above. */
static const char *native_call(Java *j, const char *name) {
  if (!strncmp(name, "integer", 7)) {
    j->integers = j->longs = 1;
    return format(j, "$native_%s", name);
  }
  if (!lookup(j->natives, name)) {
    declare(j, &j->natives, name, NULL, 0);
  }
  return format(j, "$native_%s", name);
}

/* The body of a native method, which only library/ can have. */
static const char *native_body(Java *j, const char *name) {
  const char *own = library_folder(j), *arguments = "";
  if (!own || strncmp(j->original->path, own, strlen(own))) {
    return "{ throw new Error('UnsatisfiedLinkError'); }";
  }
  for (Name *v = j->locals; v != j->descriptor->captures; v = v->next) {
    arguments = format(j, "%s%s%s", v->base ? v->base : v->name, *arguments ? "," : "",
                       arguments);
  }
  return format(j, "{ return %s(%s); }", native_call(j, name), arguments);
}

static void emit_host(Java *j) {
  if (j->system & 2) {
    language_import(j, "java/lang/SystemValues", "$System");
  }
  if (j->system & 4) {
    language_import(j, "java/lang/ref/Reference", "$Reference");
  }
  if (j->big_numbers) {
    language_import(j, "java/math/BigInteger", "$BigInteger");
    language_import(j, "java/math/BigDecimal", "$BigDecimal");
  }
  if (j->integers) {
    wrap(j, 0, integer_support, "");
  }
  for (Name *text = j->texts; text; text = text->next) {
    wrap(j, 0,
         format(j,
                "import { %s as $text_%s } from "
                "\"%s/src/compiler/frontends/java/texts.ts\"; ",
                text->name, text->name, j->frontend->compiler_root),
         "");
  }
  for (Name *native = j->natives; native; native = native->next) {
    wrap(j, 0,
         format(j,
                "import { java_%s as $native_%s } from "
                "\"%s/src/compiler/frontends/java/%s\"; ",
                native->name, native->name, j->frontend->compiler_root,
                !strncmp(native->name, "file", 4)  ? "files.c"
                : !strncmp(native->name, "zip", 3) ? "zip.c"
                : !strcmp(native->name, "print")   ? "console.c"
                : !strncmp(native->name, "weak", 4) ||
                        !strncmp(native->name, "field", 5) ||
                        !strncmp(native->name, "text", 4)
                    ? "natives.ts"
                    : "host.c"),
         "");
  }
}
