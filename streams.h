/* ---- Streams of java.io in the helpers of other packages ----
 * The streams themselves are Java classes in library/. */

/* The interfaces that texts and builders have in common. */
static int loose_type(const char *name) {
  static const char *const names[] = {"Appendable", "java.lang.Appendable", "Readable",
                                      "java.lang.Readable"};
  for (size_t i = 0; i < sizeof names / sizeof *names; i++) {
    if (!strcmp(name, names[i])) {
      return 1;
    }
  }
  return 0;
}

/* A view of a stream with one method read, write or append for all kinds of arguments.
 * Its property chars tells readers and writers from streams of bytes, and $java is the
 * stream itself. */
static const char stream_view_support[] =
    "const $views=new WeakMap<any,any>(); "
    "const $plainInput=(s:any):any=>{if(s===null||s===undefined||s.read)return s;"
    "let view=$views.get(s);if(!view){view={$java:s,"
    "chars:!s.available,read:(a?:any,o:number=0,n?:number):number=>a===undefined?"
    "s.read$$arity0():s.read$$arity3(a,o,n===undefined?a.length:n),"
    "readLine:():any=>s.readLine(),ready:():boolean=>s.ready(),"
    "readAllBytes:():any=>s.readAllBytes(),available:():number=>s.available(),"
    "skip:(n:number):number=>s.skip(n),mark:(n:number):void=>s.mark(n),"
    "reset:():void=>s.reset(),markSupported:():boolean=>s.markSupported(),"
    "close:():void=>s.close()};$views.set(s,view);}return view;}; "
    "const $plainOutput=(d:any):any=>{if(d===null||d===undefined||d.write)return d;"
    "let view=$views.get(d);if(!view){const chars=!d.write$$arity3;view={$java:d,chars,"
    "write:(v:any,o:number=0,n?:number)"
    ":void=>{if(typeof v==='number')d.write$$int(v);else if(typeof v==='string')"
    "d.write$$String(v);else{const c=n===undefined?v.length:n;if(chars)"
    "d.write$$char$array$$int$$int(v,o,c);else d.write$$arity3(v,o,c);}},"
    "append:(v:any,o?:number,n?:number):any=>{if(typeof v==='number')"
    "d.append$$char(v);else if(o===undefined)d.append$$CharSequence(v);else "
    "d.append$$arity3(v,o,n);return view;},"
    "flush:():void=>d.flush(),close:():void=>d.close()};$views.set(d,view);}return "
    "view;}; ";

static const char octet_support[] =
    "function $utfBytes(text:string,modified:boolean):number[]{let "
    "a:number[]=[];for(let i=0;i<text.length;i++){let "
    "c=text.charCodeAt(i);if(!modified&&c>=55296&&c<57344){const "
    "low=text.charCodeAt(i+1);if(c<56320&&low>=56320&&low<57344){c=65536+(c-55296)*"
    "1024+low-56320;i++;}else c=63;} "
    "if(c<128&&(!modified||c!==0))a.push(c);else{if(c<2048)a.push(192|(c>>6));else{if("
    "c<65536)a.push(224|(c>>12));else{a.push(240|(c>>18));a.push(128|((c>>12)&63));}a."
    "push(128|((c>>6)&63));}a.push(128|(c&63));}}return a;} "
    "function $utfText(bytes:number[]):string{let s='';for(let "
    "i=0;i<bytes.length;i++){let c=bytes[i]&255;if(c>=128){let "
    "n=c>=194&&c<224?1:c>=224&&c<240?2:c>=240&&c<245?3:0;const "
    "min=n===1?128:n===2?2048:65536;c=n===0?65533:c&(n===1?31:n===2?15:7);while(n>0&&i+"
    "1<bytes.length&&(bytes[i+1]&192)===128){c=c*64+(bytes[++i]&63);n--;}if(n!==0||c<"
    "min||c>1114111||(c>=55296&&c<57344))c=65533;}s+=$builderPoint(c);}return s;} ";

static int contains(Java *j, const char *text) {
  Source *normalized = j->normalized;
  j->normalized = NULL;
  append(j, "", 1);
  j->normalized = normalized;
  j->length--;
  return strstr(j->buffer, text) != NULL;
}

/* The names of the classes of java.io that helpers make. */
static void emit_streams(Java *j) {
  if (j->serial_rows) {
    language_import(j, "java/io/ByteArrayInputStream", "$BytesInput");
    language_import(j, "java/io/CharArrayReader", "$CharsInput");
  }
  if (j->image_stream) {
    language_import(j, "java/io/ModifiedUtf", "$ModifiedUtf");
  }
  if (j->streams || contains(j, "$plainInput(") || contains(j, "$plainOutput(")) {
    wrap(j, 0, stream_view_support, "");
  }
}
