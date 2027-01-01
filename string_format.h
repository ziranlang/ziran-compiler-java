/* ---- String.format ----
 * A number loses its Java type in an Object[], so a letter for each argument says it.
 */

static const char *const format_kinds[][2] = {
    {"int", "i"},   {"short", "h"},  {"byte", "y"}, {"long", "l"},
    {"float", "f"}, {"double", "d"}, {"char", "c"}, {"boolean", "b"}};

/* Writes the arguments after the pattern and the closing parenthesis. */
static const char *format_arguments(Java *j, int more) {
  const char *kinds = "";
  write_word(j, ",[");
  int count = 0;
  while (more || take(j, ",")) {
    more = 0;
    if (count++) {
      write_word(j, ",");
    }
    size_t start = j->length;
    const char *kind = operation(j, 2), *object = box_object(j, kind);
    if (object) {
      unbox(j, start, kind);
    }
    /* A box tells its class itself. */
    const char *plain = object_kind(j, object ? object : kind)
                            ? "Object"
                            : unboxed_kind(j, object ? object : kind);
    plain = plain ? plain : kind;
    const char *letter = "o";
    for (size_t i = 0; i < sizeof format_kinds / sizeof *format_kinds; i++) {
      if (!strcmp(plain, format_kinds[i][0])) {
        letter = format_kinds[i][1];
      }
    }
    size_t length = strlen(plain);
    if (count == 1 && token_is(&j->l, ")") && length > 2 &&
        !strcmp(plain + length - 2, "[]") &&
        !numeric_rank(piece(j, plain, length - 2))) {
      wrap(j, start, "...", "");
      letter = "*";
    }
    kinds = format(j, "%s%s", kinds, letter);
  }
  expect(j, ")");
  write_word(j, format(j, "],'%s')", kinds));
  j->formats = j->builders = 1;
  return "String";
}

/* The call String.format, whose name has been read. */
static const char *format_call(Java *j) {
  expect(j, "(");
  write_word(j, "$javaFormat(");
  size_t pattern = j->length;
  if (strcmp(operation(j, 2), "String")) {
    /* A locale. The numbers of every locale look like those of Locale.ROOT here. */
    j->length = pattern;
    expect(j, ",");
    operation(j, 2);
  }
  return format_arguments(j, 0);
}

static const char format_support[] =
    /* The digits of a value with PLACES decimals, rounded half up as Formatter does. */
    "function $formatRound(digits:string,point:number,places:number):string{"
    "while(point<1){digits='0'+digits;point++;}"
    "while(digits.length<point+places)digits+='0';const end=point+places;"
    "const up=digits.length>end&&digits.charCodeAt(end)>=53;"
    "digits=digits.substring(0,end);if(up){let i=end-1;let tail='';"
    "while(i>=0&&digits.charAt(i)==='9'){tail+='0';i--;}"
    "if(i<0){digits='1'+tail;point++;}else digits=digits.substring(0,i)+"
    "String.fromCharCode(digits.charCodeAt(i)+1)+tail;}"
    "return places>0?digits.substring(0,point)+'.'+digits.substring(point):digits;} "
    "function $formatReal(v:number,c:string,places:number,plain:boolean):string{"
    "const s=String(v);const e=s.indexOf('e');const m=e<0?s:s.substring(0,e);"
    "const dot=m.indexOf('.');"
    "let digits=dot<0?m:m.substring(0,dot)+m.substring(dot+1);"
    "let point=(dot<0?m.length:dot)+(e<0?0:Number(s.substring(e+1)));"
    "if(c==='f')return $formatRound(digits,point,places);"
    "while(digits.length>1&&digits.charAt(0)==='0'){digits=digits.substring(1);point--;"
    "}"
    "if(digits==='0')point=1;"
    "if(c==='g'){places=places===0?1:places;"
    "const near=$formatRound(digits,1,places-1);"
    "const power=point-(near.startsWith('10')?0:1);"
    "if(v===0||power>=-4&&power<places)"
    "return $formatRound(digits,point,v===0?places-1:places-power-1);places--;}"
    "let out=$formatRound(digits,1,places);let power=point-1;"
    "if(out.startsWith('10')){power++;out=$formatRound('1',1,places);}"
    "const size=String(Math.abs(power));"
    "return out+'e'+(power<0?'-':'+')+(size.length<2?'0':'')+size;} "
    "function $javaFormat(p:string|null,a:any[],kinds:string):string{"
    "if(p===null)throw new Error('NullPointerException');"
    "let out='';let next=0;let last=-1;const spread=kinds==='*';"
    "for(let i=0;i<p.length;){const from=i;const first=p.charAt(i++);"
    "if(first!=='%'){out+=first;continue;}"
    "const digit=(at:number):boolean=>{const u=p.charCodeAt(at);return u>=48&&u<=57;};"
    "let index=-1;let k=i;while(digit(k))k++;"
    "if(k>i&&p.charAt(k)==='$'){index=Number(p.substring(i,k))-1;i=k+1;}"
    "let flags='';while(i<p.length&&'-#+ "
    "0,(<'.includes(p.charAt(i)))flags+=p.charAt(i++);"
    "k=i;while(digit(k))k++;const width=k>i?Number(p.substring(i,k)):0;i=k;"
    "let places=-1;if(p.charAt(i)==='.'){k=++i;while(digit(k))k++;"
    "if(k===i)throw new Error('UnknownFormatConversionException: Conversion = "
    "\\'.\\'');"
    "places=Number(p.substring(i,k));i=k;}"
    "const given=p.charAt(i++);const c=given.toLowerCase();"
    "if(given===''||!'bhscdoxefgn%'.includes(c))"
    "throw new Error(\"UnknownFormatConversionException: Conversion = '\"+"
    "(given===''?'%':given)+\"'\");"
    "if(c==='n'){out+='\\n';continue;}"
    "let body='%';let sign='';let close='';let number=false;"
    "if(c!=='%'){const at=flags.includes('<')?last:index>=0?index:next++;last=at;"
    "if(at<0||at>=a.length)throw new Error(\"MissingFormatArgumentException: "
    "Format specifier '\"+p.substring(from,i)+\"'\");"
    "let v=a[at];let t=spread?'o':kinds.charAt(at);"
    "if(t==='o'&&v!==null&&v!==undefined&&v.$box){const k=v.$box;"
    "t=k==='Short'?'h':k==='Byte'?'y':k.charAt(0).toLowerCase();v=v.v;}"
    "if(t==='o')t=typeof v==='bigint'?'l':typeof "
    "v==='number'?Number.isInteger(v)?'l':'d':"
    "typeof v==='boolean'?'b':'o';"
    "const wrong=():never=>{throw new Error('IllegalFormatConversionException: '+given+"
    "' != java.lang.'+(t==='f'?'Float':t==='d'?'Double':t==='i'?'Integer':t==='l'?"
    "'Long':t==='h'?'Short':t==='y'?'Byte':t==='c'?'Character':t==='b'?'Boolean':"
    "typeof v==='string'?'String':'Object'));};"
    "if(c==='b')body=v===null?'false':t==='b'?String(v):'true';"
    "else if(v===null)body='null';"
    "else if(c==='s')body=t==='f'?$floatText(v):t==='d'?$builderDecimal(v):"
    "t==='c'?String.fromCharCode(v):String(v);"
    "else if(c==='h')body=($formatHash(v)>>>0).toString(16);"
    "else if(c==='c'){if(!'cihy'.includes(t)&&!(t==='l'))wrong();"
    "body=String.fromCodePoint(v);}"
    "else if(t==='o'&&v.$digits){const b=v.$digits(c.charCodeAt(0),places<0?6:places);"
    "if(b===null)wrong();number=true;sign=b.charAt(0)==='-'?'-':'';"
    "body=sign?b.substring(1):b;}"
    "else if('dox'.includes(c)){if(!'ihyl'.includes(t))wrong();number=true;"
    "if(c==='d'){body=String(v<0?-v:v);if(v<0)sign='-';}"
    "else{const base=c==='x'?16:8;if(v>=0)body=v.toString(base);"
    "else if(t==='l')body=(BigInt(v)+18446744073709551616n).toString(base);"
    "else body=(v+(t==='i'?4294967296:t==='h'?65536:256)).toString(base);"
    "if(flags.includes('#'))sign=c==='x'?'0x':'0';}}"
    "else{if(t!=='f'&&t!=='d'){if(t==='l'&&kinds.charAt(at)!=='l')t='d';else wrong();}"
    "if(v!==v)body='NaN';else{if(v<0||v===0&&1/v<0)sign='-';"
    "if(Math.abs(v)===Infinity)body='Infinity';"
    "else{number=true;body=$formatReal(Math.abs(v),c,places<0?6:places,true);}}}"
    "if(!number&&places>=0&&'bsh'.includes(c))body=body.substring(0,places);"
    "if(c==='d'||'efg'.includes(c)){"
    "if(flags.includes(',')&&number){let "
    "dot=body.indexOf('.');dot=dot<0?body.length:dot;"
    "for(let n=dot-3;n>0;n-=3)body=body.substring(0,n)+','+body.substring(n);}"
    "if(body!=='NaN'&&body!=='null'){"
    "if(sign==='-'){if(flags.includes('(')){sign='(';close=')';}}"
    "else if(flags.includes('+'))sign='+';else if(flags.includes(' '))sign=' ';}}}"
    "if(number&&flags.includes('0'))"
    "body=body.padStart(width-sign.length-close.length,'0');"
    "body=sign+body+close;"
    "if(given!==c)body=body.toUpperCase();"
    "out+=flags.includes('-')?body.padEnd(width):body.padStart(width);}"
    "return out;} "
    "function $formatHash(a:any):number{if(typeof a==='string'){let h=0;"
    "for(let i=0;i<a.length;i++)h=(31*h+a.charCodeAt(i))|0;return h;}"
    "return typeof a==='object'?a.hashCode():typeof a==='boolean'?a?1231:1237:a|0;} ";
