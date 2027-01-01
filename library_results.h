/* What crosses between Java code and a library. A library reads arrays and maps of
 * JavaScript and gives streams of its own, and Java has classes for each of these. */

static const char library_value_support[] =
    "const $sequenceText=(v:any):any=>v===null||v===undefined?v:v.toString(); "
    "const $libraryItems=(v:any):any=>{if(v===null||v===undefined||Array.isArray(v))"
    "return v;const a:any[]=[];for(const i=v.iterator();i.hasNext();)a.push(i.next());"
    "return a;}; "
    "const $libraryMap=(v:any):any=>{if(v===null||v===undefined||v instanceof Map)"
    "return v;const m=new Map<any,any>();"
    "for(const i=v.entrySet().iterator();i.hasNext();){const e=i.next();"
    "m.set(e.getKey(),e.getValue());}return m;}; "
    "const $javaItems=(T:any,v:any):any=>{if(v===null||v===undefined)return v;"
    "const c=new T();if(Array.isArray(v)||v instanceof Set)v.forEach((x:any)=>{"
    "c.add(x);});else for(const i=v.iterator();i.hasNext();)c.add(i.next());return "
    "c;}; "
    "const $libraryKeys=(v:any):any[]=>{const a:any[]=[];for(const i=v.__map.keys();"
    "i.hasNext();)a.push(i.next());return a;}; "
    "const $libraryMaps=new WeakMap<any,any>(); "
    "const $javaMap=(T:any,L:any,M:any,v:any):any=>{if(v===null||v===undefined)return "
    "v;"
    /* The map of the library itself, unless it holds lists of the library. */
    "if(!(v instanceof Map)&&!$libraryKeys(v).some((k:any)=>Array.isArray(v.get(k)))){"
    "let m=$libraryMaps.get(v);if(!m){m=new M();m.store={has:(k:any)=>v.containsKey(k),"
    "read:(k:any)=>v.get(k),write:(k:any,x:any)=>{v.put(k,x);},drop:(k:any)=>{"
    "v.remove(k);},clear:()=>{v.clear();},size:()=>v.size(),names:()=>$libraryKeys(v)};"
    "$libraryMaps.set(v,m);}return m;}"
    "const m=new T(),put=(x:any,k:any):void=>{m.put(k,Array.isArray(x)?$javaItems(L,x)"
    ":x);};if(v instanceof Map)v.forEach(put);else $libraryKeys(v).forEach((k:any)"
    "=>put(v.get(k),k));return m;}; "
    "const $javaRandom=(v:any):any=>{if(v&&!v.nextInt$$arity0){"
    "v.nextInt$$arity0=()=>v.nextInt();v.nextInt$$arity1=(n:number)=>v.nextInt(n);"
    "v.nextInt$$arity2=(a:number,b:number)=>a+v.nextInt(b-a);}return v;}; ";

static const char library_locale_support[] =
    "const $javaLocale=(v:any):any=>v===null||v===undefined||v instanceof $jdkLocale?v:"
    "new $jdkLocale(v.getLanguage(),v.getCountry(),v.getVariant()); ";

static const char stream_entry_support[] =
    "const $libraryInput=(k:string,v:any):any=>v===null||v===undefined||v instanceof "
    "$JavaInput?v:new $JavaInput(k,v); "
    "const $libraryOutput=(k:string,v:any):any=>v===null||v===undefined||v instanceof "
    "$JavaOutput?v:new $JavaOutput(k,v); ";

/* The stream of java.io that passes everything on to the one of the library. */
static const char *passing_stream(const char *name) {
  return !strncmp(name, "Buffered", 8)   ? name
         : !strcmp(name, "InputStream")  ? "FilterInputStream"
         : !strcmp(name, "OutputStream") ? "FilterOutputStream"
         : !strcmp(name, "Reader")       ? "FilterReader"
         : !strcmp(name, "Writer")       ? "FilterWriter"
                                         : NULL;
}

/* Whether KIND is the class NAME of java.util or java.lang. */
static int java_kind(Java *j, const char *kind, const char *name) {
  Name *class = class_of(j, kind);
  if (class && class->home) {
    return !strcmp(class->name, name);
  }
  kind += !strncmp(kind, "java.util.", 10) || !strncmp(kind, "java.lang.", 10) ? 10 : 0;
  size_t n = strcspn(kind, "<");
  return n == strlen(name) && !strncmp(kind, name, n);
}

static int library_kind_of(Java *j, const char *kind) {
  Name *class = class_of(j, kind);
  return class && class->prefix;
}

/* The argument from START to END, of type KIND, for METHOD of a library. */
static void library_argument(Java *j, Name *method, const char *parameter, size_t start,
                             size_t end, const char *kind) {
  if (!method->declaring->prefix || !strcmp(kind, "null")) {
    return;
  }
  const char *before = NULL;
  if (library_kind_of(j, kind)) {
    return;
  }
  if (!strcmp(parameter, "CharSequence")) {
    /* A library reads its texts at once, so it gets the one of this moment. */
    before = strcmp(kind, "String") ? "$sequenceText(" : NULL;
  } else if (java_kind(j, parameter, "Iterable") ||
             java_kind(j, parameter, "Iterator")) {
    /* The entry asks for the iterator as Java does. */
    before = "(";
  } else if (java_kind(j, parameter, "List")) {
    before = "$libraryItems(";
  } else if (java_kind(j, parameter, "Map")) {
    before = "$libraryMap(";
  } else if (shipped_kind(j, parameter)) {
    before = "(";
  }
  if (before) {
    j->library_values = 1;
    wrap(j, end, " as any)", "");
    wrap(j, start, before, "");
  }
}

/* KIND is the type of the expression from START, a member that a library declares. */
static void library_result(Java *j, size_t start, const char *kind) {
  if (j->loose_dot) {
    /* The receiver is any value, so that its declared type does not matter. */
    wrap(j, j->loose_dot, " as any)", "");
    wrap(j, start, "(", "");
    j->loose_dot = 0;
    j->lambda_result = 1;
    if (!strcmp(kind, "long")) {
      j->longs = 1;
      wrap(j, start, "$longFrom(", ")");
    }
  }
  if (j->lambda_result) {
    j->lambda_result = 0;
    if (reference_kind(kind)) {
      wrap(j, start, "(",
           !strcmp(kind, "Object")
               ? " as any)"
               : format(j, " as any as %s)", storage_type(j, kind)));
    }
  }
  if (!j->library_member) {
    return;
  }
  j->library_member = 0;
  if (token_is(&j->l, "=") && !after(j, "=")) {
    return;
  }
  const char *stream = stream_type(kind);
  const char *passing = stream ? passing_stream(kind + 8) : NULL;
  const char *array = strchr(kind, '[');
  Name *class = class_of(j, kind);
  int variable = j->variable_result;
  j->variable_result = 0;
  if (!array && class && variable && (class->prefix || class->is_annotation)) {
    /* The arguments of a class or a call can tell more in Java than in the entry. */
    wrap(j, start, "(", format(j, " as any as %s)", storage_type(j, kind)));

  } else if (!array && token_is(&j->l, ".") && class && !class->prefix &&
             !class->home) {
    /* A class of the program comes from a class object, whose type does not tell it. */
    wrap(j, start, "(", format(j, " as unknown as %s)", storage_type(j, kind)));
  } else if (passing) {

    int input = !strcmp(stream, "$JavaInput");
    j->inputs = j->redirect = j->stream_entries = 1;
    wrap(j, start, format(j, "$library%s('%s',", input ? "Input" : "Output", passing),
         ")");
  } else if (java_kind(j, kind, "Map") || java_kind(j, kind, "Set")) {
    /* Only such a result needs the classes of java.util. */
    int map = java_kind(j, kind, "Map");
    Name *items = jdk_class(j, map ? "java.util.ArrayList" : "java.util.HashSet"),
         *table = map ? jdk_class(j, "java.util.HashMap") : NULL,
         *live = map ? jdk_class(j, "java.util.LibraryMap") : NULL;
    if (items && table && live) {
      j->library_values = 1;
      wrap(j, start,
           format(j, "$javaMap(%s,%s,%s,", library_value(j, table),
                  library_value(j, items), library_value(j, live)),
           ")");
    } else if (items && !map) {
      j->library_values = 1;
      wrap(j, start, format(j, "$javaItems(%s,", library_value(j, items)), ")");
    }
  } else if (locale_type(kind) && !strcmp(kind, "java.util.Locale")) {
    j->locales = j->library_locales = 1;
    wrap(j, start, "$javaLocale(", ")");
  } else if (java_kind(j, kind, "Random")) {
    /* Without the class of java.util, the generator keeps the type of the library. */
    Name *random = jdk_class(j, "java.util.Random");
    if (random) {
      j->library_values = 1;
      wrap(j, start, "($javaRandom(",
           format(j, ") as %s)", library_storage(j, random, kind)));
    }
  } else if (array ? array[2] || reference_kind(piece(j, kind, (size_t)(array - kind)))
                   : java_kind(j, kind, "StringBuilder") ||
                         (*kind && functional_method(j, kind) != NULL)) {
    /* The entry tells more than Java: elements that can be null, or a function. */
    wrap(j, start, "(", format(j, " as unknown as %s)", storage_type(j, kind)));
  }
}
