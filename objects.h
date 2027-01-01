/* The null checks preserve eager argument evaluation but defer supplier calls. */
static const char *objects_call(Java *j) {
  if (j->l.token.kind != TOK_NAME) {
    return NULL;
  }
  Lexer look;
  const char *op = sdk_call(j, "java.util.Objects", &look);
  if (!op) {
    return NULL;
  }
  static const char *methods[] = {"isNull",
                                  "nonNull",
                                  "equals",
                                  "deepEquals",
                                  "compare",
                                  "hashCode",
                                  "hash",
                                  "checkIndex",
                                  "checkFromToIndex",
                                  "checkFromIndexSize",
                                  "toString",
                                  "requireNonNull",
                                  "requireNonNullElse",
                                  "requireNonNullElseGet",
                                  NULL};
  int i = 0;
  while (methods[i] && strcmp(op, methods[i])) {
    i++;
  }
  if (!methods[i]) {
    return NULL;
  }
  while (j->l.token.start < look.token.start) {
    next(j);
  }
  j->objects = 1;
  write_word(j, "$objectStatic");
  if ((i > 1 && i < 4) || i == 5 || i == 6 || i == 10) {
    /* The class of a number decides here. */
    expect(j, "(");
    write_word(j, format(j, "('%s'", op));
    while (!token_is(&j->l, ")")) {
      write_word(j, ",");
      size_t start = j->length;
      if (i == 10) {
        number_text(j, start, operation(j, 2));
      } else {
        expression(j, "Object");
      }
      if (!take(j, ",")) {
        break;
      }
    }
    expect(j, ")");
    write_word(j, ")");
  } else {
    argument_list(j, format(j, "'%s'", op));
  }
  return i < 4 ? "boolean" : i < 10 ? "int" : i == 10 ? "String" : "";
}

/* An object without an own hashCode keeps the number it gets here. */
static const char identity_support[] =
    "let $identities:WeakMap<object,number>|null=null;let $identityCount=0;"
    "export function $identity(a:any):number{if(a===null)return 0;"
    "if($identities===null)$identities=new WeakMap<object,number>();"
    "const known=$identities;"
    "let hash=known.get(a);if(hash===undefined){"
    "$identityCount=($identityCount+0x3c6ef35f)&0x7fffffff;"
    "hash=$identityCount;known.set(a,hash);}return hash;} "
    "export function $plainText(a:any,name:string):string{const h:number="
    "typeof a.hashCode==='function'?a.hashCode():$identity(a);"
    "return name+'@'+(h>>>0).toString(16);} ";

/* The library class whose module numbers the objects of all files. */
static void identity_table(Java *j) {
  const char *path = library_path(j, "java/lang/Identity");
  if (path && !strcmp(path, j->original->path)) {
    wrap(j, 0, identity_support, "");
  }
}

static const char objects_support[] =
    "function $objectEqual(a:any,b:any,deep:boolean):boolean{if(a===b)return "
    "true;if(a===null||b===null)return "
    "false;if(deep&&Array.isArray(a)&&Array.isArray(b)){if(a.length!==b.length)return "
    "false;for(let i=0;i<a.length;i++)if(!$objectEqual(a[i],b[i],true))return "
    "false;return true;}return typeof a.equals==='function'&&a.equals(b);} "
    "function $objectHash(a:any):number{if(a===null)return 0;if(typeof "
    "a==='boolean')return a?1231:1237;if(typeof a==='number')return "
    "Number.isInteger(a)&&(a|0)!==a?(a|0)^((a-(a>>>0))/4294967296):a|0;"
    "if(typeof a==='bigint'){const b:bigint=a;"
    "return Number(BigInt.asIntN(32,b^b>>32n));}if(typeof "
    "a==='string'){let h=0;for(let "
    "i=0;i<a.length;i++)h=(31*h+a.charCodeAt(i))|0;return h;}"
    "return typeof a.hashCode==='function'?a.hashCode():$identity(a);} "
    "const $equalTo=(a:any,b:any):boolean=>{if(a===null||a===undefined)"
    "throw new Error('NullPointerException');return $objectEqual(a,b,false);}; "
    "const $hashOf=(a:any):number=>{if(a===null||a===undefined)"
    "throw new Error('NullPointerException');return $objectHash(a);}; "
    "function $objectText(a:any):string{"
    "if(a===null)throw new Error('NullPointerException');return String(a);} "
    "function $objectStatic(op:string,...args:any[]):any{const x=args[0];const "
    "y=args[1];const z=args[2];if(op==='isNull')return "
    "x===null;if(op==='nonNull')return x!==null; "
    "if(op==='equals'||op==='deepEquals')return "
    "$objectEqual(x,y,op==='deepEquals');if(op==='compare')return "
    "x===y?0:z.compare(x,y); "
    "if(op==='hashCode')return $objectHash(x);if(op==='hash'){const "
    "a=args.length===1&&Array.isArray(x)?x:args;let h=1;for(let "
    "i=0;i<a.length;i++)h=(31*h+$objectHash(a[i]))|0;return h;} "
    "if(op==='toString')return x===null?args.length===2?y:'null':x.toString(); "
    "if(op==='requireNonNull'){if(x===null)throw new "
    "Error('NullPointerException'+(args.length===1||y===null?'':': '+(typeof "
    "y==='string'?y:y.get())));return x;} "
    "if(op==='requireNonNullElse'||op==='requireNonNullElseGet'){if(x!==null)return "
    "x;if(y===null)throw new Error('NullPointerException');const "
    "result=op==='requireNonNullElse'?y:y.get();if(result===null)throw new "
    "Error('NullPointerException');return result;} "
    "if(op==='checkIndex'?x<0||x>=y:op==='checkFromToIndex'?x<0||x>y||y>z:x<0||y<0||x>"
    "z-y)throw new Error('IndexOutOfBoundsException: '+(op==='checkIndex'?'Index '+x:"
    "'Range ['+x+', '+(op==='checkFromToIndex'?'':x+' + ')+y+')')+' out of bounds for "
    "length '+(op==='checkIndex'?y:z));return x;} ";
