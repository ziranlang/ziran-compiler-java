/* One descriptor per reified type in a program. A reference array keeps its
 * allocation-time component even through a covariant alias. The module of
 * library/java/lang/ClassTable.java holds this code for all files of a program. */
static const char class_support[] =
    "export class $JavaClass { "
    "get $javaName():string{return 'java.lang.Class';} "
    "get '[[java:java.lang.Class]]'():boolean{return true;} "
    /* SDK callback contracts use this nominal type for Class<?> filters. */
    "  $java_lang_Class!:never; "
    "  name: string; component: $JavaClass | null; accepts: (v: unknown) => boolean; "
    /* PARENT is the name of the superclass and PARENTS of all supertypes. */
    "  primitiveCode: string; modifiers: number; form: string; "
    "  parent: string | null = null; parents: string[] | null = null; "
    "  constructor(name: string, component: $JavaClass | null, code: string, "
    "modifiers: number, test: (v: unknown) => "
    "boolean, form: string) { "
    "    this.name = name; this.component = component; this.accepts = test; "
    "    this.primitiveCode = code; this.modifiers = modifiers; "
    "    this.form = form; "
    "  } "
    "  annotations: Map<string, () => any[]> = new Map<string, () => any[]>(); "
    "  containers: Map<string, string> = new Map<string, string>(); "
    "  getAnnotationsByType(t: $JavaClass): any[] { "
    "    const values = this.annotations.get(t.name); "
    "    return values ? values() : []; "
    "  } "
    "  isAnnotationPresent(t: $JavaClass): boolean { "
    "    return this.containers.has(t.name) || "
    "this.getAnnotationsByType(t).length === 1; "
    "  } "
    "  getAnnotation(t: $JavaClass): any { "
    "    const element = this.containers.get(t.name); "
    "    if (element) return { value: () => "
    "this.getAnnotationsByType($findClass(element)) }; "
    "    const values = this.getAnnotationsByType(t); return values.length === 1 ? "
    "values[0] : null; "
    "  } "
    "  intFields: Map<string,boolean> = new Map<string,boolean>(); "
    "  getDeclaredField(name: string): any { "
    "    if (!this.intFields.has(name)) throw new Error('NoSuchFieldException'); "
    "    let accessible = false; const owner = this; "
    "    return { setAccessible: (flag: boolean) => { accessible = flag; }, "
    "      setInt: (receiver: any, value: number) => { "
    "        if (!owner.accepts(receiver)) throw new "
    "Error('IllegalArgumentException'); "
    "        if (!accessible && owner.intFields.get(name)) throw new "
    "Error('IllegalAccessException'); "
    "        receiver[name] = value | 0; "
    "      }, getInt: (receiver: any) => receiver[name] }; "
    "  } "
    "  bootstrap = false; "
    "  initialize: (() => void) | null = null; "
    "  create: (() => any) | null = null; fieldTypes: any = null; "
    "  elementTypes: any = null; constants: (() => any[]) | null = null; "
    /* MEMBERS lists the members as member_metadata.h of libGDX does, VALUE is the
     * class itself and BUILD calls the constructor that START names. */
    "  members: string | null = null; value: (() => any) | null = null; "
    "  build: ((start: string, a: any[]) => any) | null = null; "
    /* NOTES has the annotations of the class and of its members, by their rows. */
    "  notes: Map<string, () => any> = new Map<string, () => any>(); "
    "  noted(row: string): any { const f = this.notes.get(row); return f ? f() : null; "
    "} "
    "  find(name: string): any { return $javaTypes.get(name) || null; } "
    "  named(name: string): any { return $knownClass(name); } "
    "  getClassLoader(): any { return this.bootstrap ? null : $applicationLoader; } "
    "  module: any = null; "
    "  getModule() { return this.module; } "
    "  getModifiers(): number { if(this.modifiers < 0) throw new "
    "Error('Missing class modifiers'); return this.modifiers; } "
    "  getName(): string { return this.name; } "
    "  isPrimitive(): boolean { return this.primitiveCode !== ''; } "
    "  getTypeName(): string { "
    "    return this.component ? this.component.getTypeName() + '[]' : this.name; "
    "  } "
    "  getPackageName(): string { "
    "    if (this.component) return this.component.getPackageName(); "
    "    if (this.isPrimitive()) return 'java.lang'; "
    "    return this.name.substring(0, this.name.lastIndexOf('.')); "
    "  } "
    "  descriptorString(): string { "
    "    if (this.component) return '[' + this.component.descriptorString(); "
    "    if (this.isPrimitive()) return this.primitiveCode; "
    "    return 'L' + this.name.split('.').join('/') + ';'; "
    "  } "
    "  isArray(): boolean { return this.component !== null; } "
    "  componentType(): any { return this.component; } "
    "  getComponentType(): any { return this.component; } "
    "  isInstance(value: unknown): boolean { return this.accepts(value); } "
    "  getSimpleName(): string { "
    "    if (this.component) return this.component.getSimpleName() + '[]'; "
    "    const n = this.name; "
    "    let i = Math.max(n.lastIndexOf('.'), n.lastIndexOf('$')) + 1; "
    "    while (n.charCodeAt(i) >= 48 && n.charCodeAt(i) < 58) i++; "
    "    return n.substring(i); "
    "  } "
    "  getCanonicalName(): string | null { "
    "    if (this.component) { const c = this.component.getCanonicalName(); "
    "return c === null ? c : c + '[]'; } "
    "    const code = this.name.charCodeAt(this.name.lastIndexOf('$') + 1); "
    "    return this.name.indexOf('$') >= 0 && code >= 48 && code < 58 ? null : "
    "this.name.split('$').join('.'); "
    "  } "
    "  isInterface(): boolean { "
    "    return this.form === 'interface' || this.modifiers > 0 && "
    "(this.modifiers & 512) > 0; "
    "  } "
    "  isEnum(): boolean { return this.form === 'enum'; } "
    "  isRecord(): boolean { return this.form === 'record'; } "
    "  toString(): string { "
    "    return (this.isPrimitive() ? '' : this.isInterface() ? 'interface ' : "
    "'class ') + this.name; "
    "  } "
    "  getSuperclass(): any { "
    "    if (this.isInterface() || this.isPrimitive() || this.name === "
    "'java.lang.Object') return null; "
    "    if (this.component) return $knownClass('java.lang.Object'); "
    "    if (this.parent === null) throw new Error('Missing superclass of ' + "
    "this.name); "
    "    return $knownClass(this.parent); "
    "  } "
    "  equals(other: unknown): boolean { return other === this; } "
    "  hashCode(): number { let h = 7; for (let i = 0; i < this.name.length; i++) "
    "h = (Math.imul(h, 31) + this.name.charCodeAt(i)) | 0; return h; } "
    "  isAssignableFrom(t: $JavaClass): boolean { "
    "    if (this === t) return true; if (t.isPrimitive()) return false; "
    "    if (this.name === 'java.lang.Object') return true; "
    "    if (this.component && t.component) return "
    "this.component.isAssignableFrom(t.component); "
    "    if (t.component) return this.name === 'java.lang.Cloneable' || "
    "this.name === 'java.io.Serializable'; "
    "    if (!t.parents) throw new Error('Missing supertypes of ' + t.name); "
    "    return t.parents.indexOf(this.name) >= 0; "
    "  } "
    "  cast(value: any): any { "
    "    if (value != null && !this.accepts(value)) throw new "
    "Error('ClassCastException'); return value; "
    "  } "
    "  getEnumConstants(): any { return this.constants ? this.constants() : null; } "
    "  getDeclaredConstructor(): $JavaClass { "
    "    if (!this.create) throw new Error('NoSuchMethodException'); return this; "
    "  } "
    "  getConstructor(): $JavaClass { return this.getDeclaredConstructor(); } "
    "  newInstance(): any { "
    "    if (!this.create) throw new Error('InstantiationException'); "
    "    return this.create(); "
    "  } "
    "} ";

/* An object knows its class if a file of the program asks for classes. The markers of
 * any other object name its class and supertypes, the class last. */
static const char class_registry[] =
    "const $javaTypes = new Map<string, $JavaClass>(); "
    "export function $class(name: string, component: $JavaClass | null, code: string, "
    "modifiers: number, test: (v: unknown) => boolean, form: string): $JavaClass { "
    "  const known = $javaTypes.get(name); "
    "  if (known) { if (known.modifiers < 0) known.modifiers = modifiers; "
    "if (!known.form) known.form = form; return known; } "
    "  const made = new $JavaClass(name, component, code, modifiers, test, form); "
    "  $javaTypes.set(name, made); return made; "
    "} "
    "export function $namedClass(name: string): $JavaClass { "
    "  return $class(name, null, '', -1, (value: any) => $getClass(value).name === "
    "name, ''); "
    "} "
    /* The class of a value of a basic type, also in a program that does not name it. */
    "function $basicClass(name: string): $JavaClass { "
    "  const full = 'java.lang.' + name, known = $javaTypes.get(full); "
    "  if (known && known.parents) return known; "
    "  const made = known || $class(full, null, '', 17, (value: any) => "
    "$getClass(value).name === full, ''); "
    "  const number = !['String', 'Boolean', 'Character'].includes(name); "
    "  made.parent = number ? 'java.lang.Number' : 'java.lang.Object'; "
    "  made.parents = ['java.lang.Object', 'java.lang.Comparable', "
    "'java.io.Serializable']; "
    "  if (number) { made.parents.push('java.lang.Number'); "
    "const base = $knownClass('java.lang.Number'); "
    "if (!base.parents) { base.parent = 'java.lang.Object'; base.parents = "
    "['java.lang.Object', 'java.io.Serializable']; } } "
    "  if (name === 'String') made.parents.push('java.lang.CharSequence'); "
    "  return made; "
    "} "
    /* The class of a NAME that a library knows, which may be an array or a number. */
    "export function $knownClass(name: string): $JavaClass { "
    "  const known = $javaTypes.get(name), codes = 'ZBSCIJFD', words = ['boolean', "
    "'byte', 'short', 'char', 'int', 'long', 'float', 'double']; "
    "  if (known) return known; "
    "  if (name.startsWith('[')) { "
    "    const at = codes.indexOf(name.charAt(1)), item = at >= 0 ? words[at] : "
    "name.startsWith('[L') ? name.substring(2, name.length - 1) : name.substring(1); "
    "    return $class(name, $knownClass(item), '', 1041, (v: unknown) => v != null && "
    "$getClass(v).name === name, ''); } "
    "  const at = words.indexOf(name); "
    "  return at < 0 ? $namedClass(name) : $class(name, null, codes.charAt(at), 1041, "
    "(v: unknown) => false, ''); "
    "} "
    "function $markedClass(v: any): $JavaClass { "
    "  if (typeof v.typeName === 'string') return $namedClass(v.typeName); "
    "  if (typeof v.$javaName === 'string') return $namedClass(v.$javaName); "
    "  if (Array.isArray(v)) return $knownClass('[Ljava.lang.Object;'); "
    "  let name = ''; const parents: string[] = []; "
    "  for (const key in v) if (key.startsWith('[[java:')) { "
    "    if (name) parents.push(name); name = key.substring(7, key.length - 2); } "
    "  const library = !name; if (library) name = v.__gdxConcreteClass; "
    "  if (!name && (v instanceof Error || typeof v.message === 'string' || "
    "typeof v.name === 'string')) "
    "return $namedClass($errorClass(v)); "
    "  if (!name) throw new Error('ClassNotFoundException'); "
    "  const mark = '[[java:' + name + ']]'; "
    "  const cls = $class(name, null, '', -1, (value: any) => typeof value === "
    "'object' && value !== null && mark in value, ''); "
    "  if (!library) { if (!cls.parents) cls.parents = parents; v.$javaClass = cls; } "
    "  return cls; "
    "} "
    "const $applicationLoader = { loadClass: (name: string) => $findClass(name) }; "
    "export function $findClass(name: string): $JavaClass { "
    "  const cls = $javaTypes.get(name); "
    "  if (!cls) throw new Error('ClassNotFoundException'); return cls; "
    "} "
    "export function $forName(name: string): $JavaClass { "
    "  const cls = $findClass(name); const init = cls.initialize; if (init) init(); "
    "return cls; "
    "} "
    "const $javaArrays = new WeakMap<object, $JavaClass>(); "
    "export function $javaArray<T>(type: $JavaClass, a: T[]): T[] { "
    "  $javaArrays.set(a, type); return a; "
    "} "
    "export function $getClass(v: any): $JavaClass { "
    "  if (v == null) throw new Error('NullPointerException'); "
    "  if (typeof v === 'string') return $basicClass('String'); "
    "  if (typeof v === 'boolean') return $basicClass('Boolean'); "
    "  if (typeof v === 'bigint') return $basicClass('Long'); "
    "  if (typeof v === 'number') return $basicClass(Number.isInteger(v) ? "
    "'Integer' : 'Double'); "
    "  if (v.$box) return $basicClass(v.$box); "
    "  return v.$javaClass || $javaArrays.get(v) || $markedClass(v); "
    "} "
    "export function $isArray(v: any, type: $JavaClass): boolean { "
    "  if (!Array.isArray(v)) return false; const have = $javaArrays.get(v); "
    "  if (have === type) return true; "
    "  const want = type.component!, item = have && have.component; "
    "  if (item) { "
    "    if (item.isPrimitive() || want.isPrimitive()) return false; "
    "    if (want.name === 'java.lang.Object') return true; "
    "    if (item.component) return want.component !== null && v.every((x: any) => "
    "x === null || $isArray(x, want)); "
    "    return item.parents ? item.parents.indexOf(want.name) >= 0 : "
    "v.every((x: any) => x === null || want.accepts(x)); } "
    /* A library gave this array, so only its items tell what it holds. */
    "  const first = typeof v[0], code = want.primitiveCode; "
    "  if (v.length === 0) return true; "
    "  return code ? first === (code === 'Z' ? 'boolean' : 'number') : "
    "first !== 'number' && first !== 'boolean' && v.every((x: any) => x === null || "
    "(want.component ? $isArray(x, want) : want.name === 'java.lang.Object' || "
    "want.accepts(x))); "
    "} "
    "export function $checkedStore<T>(a: object, v: T): T { "
    "  const type = $javaArrays.get(a); "
    "  if (type && type.component && v != null && !type.component.accepts(v)) "
    "    throw new Error('ArrayStoreException: '+(typeof v==='object'&&!(v as "
    "any).$box?"
    "$getClass(v).getName():'java.lang.'+(typeof v==='string'?'String':"
    "typeof v==='boolean'?'Boolean':typeof v==='number'?Number.isInteger(v)?'Integer':"
    "'Double':(v as any).$box))); "
    "  return v as T; "
    "} ";

static const char *primitive_descriptor(const char *name) {
  static const char *names[] = {"boolean", "byte",  "short",  "char", "int",
                                "long",    "float", "double", "void"};
  static const char *codes[] = {"Z", "B", "S", "C", "I", "J", "F", "D", "V"};
  for (unsigned i = 0; i < sizeof names / sizeof *names; i++) {
    if (!strcmp(name, names[i])) {
      return codes[i];
    }
  }
  return NULL;
}

static const char *binary_name(Java *j, const char *name) {
  if (strchr(name, '[')) {
    const char *element = source_text(j->l.source->arena, name, strlen(name) - 2);
    const char *code = primitive_descriptor(element);
    if (code) {
      return format(j, "[%s", code);
    }
    return format(j, strchr(element, '[') ? "[%s" : "[L%s;", binary_name(j, element));
  }
  if (primitive_descriptor(name)) {
    return name;
  }
  const SdkType *sdk = sdk_type_info(j, name);
  if (sdk) {
    return sdk->binary;
  }
  const char *throwable = throwable_named(j, name);
  if (throwable) {
    return throwable;
  }
  const Name *class = class_of(j, name);
  if (class && class->home) {
    const char *package = class->home->package;
    return package ? format(j, "%s.%s", package, class->name) : class->name;
  }
  Name *descriptor = reified_declaration(j, name);
  if (descriptor && descriptor->type) {
    return descriptor->type + (*descriptor->type == '$');
  }
  name = descriptor && descriptor->binary ? descriptor->binary : name;
  const SdkType *common =
      descriptor || class ? NULL : sdk_type_info(j, format(j, "java.lang.%s", name));
  if (common) {
    return common->binary;
  }
  return j->package ? format(j, "%s.%s", j->package, name) : name;
}

/* The JDK numbers the local classes of one name inside each class. */
static const char *local_binary(Java *j, const Name *outer, const char *simple) {
  const char *name;
  for (int i = 1;; i++) {
    name = format(j, "%s$%d%s", outer->binary ? outer->binary : outer->name, i, simple);
    if (!lookup(j->local_names, name)) {
      break;
    }
  }
  declare(j, &j->local_names, name, NULL, 0);
  return j->local_names->name;
}

/* NAME with points before nested classes. */
static const char *pointed_name(Java *j, const char *name) {
  char *out = source_text(j->l.source->arena, name, strlen(name));
  for (char *p = out; *p; p++) {
    *p = *p == '$' ? '.' : *p;
  }
  return out;
}

static const char *canonical_name(Java *j, const char *name) {
  return pointed_name(j, binary_name(j, name));
}

/* The description of a nested class has its name with points. */
static const SdkType *described_class(Java *j, const char *name) {
  return sdk_type_info(j, pointed_name(j, name));
}

static const char *class_object(Java *j, const char *name) {
  Name *existing = lookup(j->literals, name);
  if (existing) {
    return existing->type;
  }
  Name *class = class_of(j, name);
  if (class && class->home) {
    /* A class of another file has one object, with its package in the name or not. */
    for (Name *other = j->literals; other; other = other->next) {
      if (class_of(j, other->name) == class) {
        return other->type;
      }
    }
  }
  const char *component = "null";
  if (strchr(name, '[')) {
    component =
        class_object(j, source_text(j->l.source->arena, name, strlen(name) - 2));
  }
  const char *key = format(j, "$class%u", ++j->serial);
  declare(j, &j->literals, name, key, 0);
  j->literals->base = component;
  Name *local = lookup(j->declared_types, name);
  if (local && local->binary) {
    /* The name of a local class is unknown after its block. */
    j->literals->binary = binary_name(j, name);
    j->literals->container = type_test(j, name);
  }
  return key;
}

/* ---- What annotations say ---- */

static Name *annotation_type(Java *j, const char *name) {
  Name *type = lookup(j->declared_types, name), *inner = NULL;
  for (Name *class = j->descriptor; class && !(type && type->is_annotation);
       class = class->lexical) {
    const char *found = inner_class(j, class, name, &inner);
    type = found ? class_of(j, found) : NULL;
  }
  if (!type || !type->is_annotation) {
    type = class_of(j, name);
  }
  return type && type->is_annotation ? type : NULL;
}

static void annotation_object(Java *j, Name *use, Name *type);

/* One value may stand for a list with one item. */
static void annotation_value(Java *j, const char *kind) {
  size_t n = strlen(kind);
  if (kind[n - 1] == ']') {
    const char *item = piece(j, kind, n - 2);
    int several = take(j, "{");
    write_word(j, "[");
    while (!several || !token_is(&j->l, "}")) {
      annotation_value(j, item);
      if (!several || !take(j, ",")) {
        break;
      }
      write_word(j, ",");
    }
    if (several) {
      expect(j, "}");
    }
    write_word(j, "]");
  } else if (token_is(&j->l, "@")) {
    Name *list = NULL, **tail = &list;
    read_annotation(j, &tail);
    Name *type = annotation_type(j, list->name);
    if (!type) {
      error(j, "expected an annotation type");
    }
    annotation_object(j, list, type);
  } else {
    expression(j, kind);
  }
}

static const char *defaults_of(Java *j, const Name *type) {
  for (Name *m = type->members; m; m = m->next) {
    if (m->given) {
      return format(j, "%s$defaults", type->name);
    }
  }
  return NULL;
}

/* An object with a method for each element, as a proxy of the JDK has them. */
static void annotation_object(Java *j, Name *use, Name *type) {
  Lexer after_use = j->l;
  size_t consumed = j->consumed;
  const char *defaults = defaults_of(j, type);
  write_word(j, "{");
  if (defaults) {
    if (type->home && !own_module(j, type)) {
      emit_import(j, defaults, type->container, 1);
    }
    write_word(j, format(j, "...%s,", defaults));
  }
  if (use->given) {
    j->l = *use->given;
    j->consumed = j->l.token.start;
    while (!take(j, ")")) {
      const char *name = "value";
      if (j->l.token.kind == TOK_NAME && after(j, "=")) {
        name = identifier(j);
        expect(j, "=");
      }
      Name *element = lookup(type->members, name);
      if (!element) {
        error(j, "unknown annotation element");
      }
      write_word(j, format(j, "%s: () =>", name));
      size_t start = j->length;
      annotation_value(j, seen_kind(j, type, element->type));
      wrap(j, start, "(", "),");
      take(j, ",");
    }
  }
  write_word(j, "}");
  j->l = after_use;
  j->consumed = consumed;
}

static void annotation_defaults(Java *j, Name *type) {
  if (!defaults_of(j, type)) {
    return;
  }
  write_word(j, format(j, "%s const %s: any = {", type->is_local ? "" : "export",
                       defaults_of(j, type)));
  for (Name *m = type->members; m; m = m->next) {
    if (m->given) {
      j->l = *m->given;
      j->consumed = j->l.token.start;
      write_word(j, format(j, "%s: () =>", m->name));
      size_t start = j->length;
      annotation_value(j, m->type);
      wrap(j, start, "(", "),");
    }
  }
  write_word(j, "};");
}

/* The annotations that a program can read at ITEM of CLASS. */
static void annotation_record(Java *j, Name *class, Name *item) {
  Java scope = *j;
  j->descriptor = class;
  j->owner = class->name;
  j->members = class->members;
  j->locals = NULL;
  write_word(j, "{");
  for (Name *a = item->annotations; a; a = a->next) {
    Name *type = annotation_type(j, a->name);
    if (type && type->retained) {
      write_word(j, format(j, "'%s':", binary_name(j, type->name)));
      annotation_object(j, a, type);
      write_word(j, ",");
    }
  }
  write_word(j, "}");
  j->descriptor = scope.descriptor;
  j->owner = scope.owner;
  j->members = scope.members;
  j->locals = scope.locals;
}

/* The record of a class in a statement that fills it. In the library, a record that
 * nothing reads is left out with what fills it: see codegen/pure.h. A program can look
 * up its classes by name. */
static const char *record(Java *j, const Name *item) {
  return library_source(j, j->original->path) ? format(j, "/*@__PART__*/%s", item->type)
                                              : item->type;
}

/* Build the visible groups from the nearest declaration. An inherited
 * group is hidden as a whole when the subclass declares the same annotation. */
static void visible_annotations(Java *j, Name *item) {
  Name *d = lookup(j->declared_types, item->name);
  if (d && d->lazy) {
    write_word(j, format(j, "%s.initialize = () => %s.$initialize();", record(j, item),
                         d->name));
  }
  const char *base =
      source_text(j->original->arena, item->name, strcspn(item->name, "["));
  if (primitive_descriptor(base) || !strncmp(binary_name(j, base), "java.", 5)) {
    write_word(j, format(j, "%s.bootstrap = true;", record(j, item)));
  }
  if (d && !d->is_record) {
    for (Name *m = d->members; m; m = m->next) {
      if (!m->is_method && !m->is_static && !strcmp(m->type, "int") &&
          !strcmp(field_storage(j, d, m), m->name)) {
        write_word(j, format(j, "%s.intFields.set('%s',%s);", record(j, item), m->name,
                             m->is_final ? "true" : "false"));
      }
    }
  }
  Name *seen = NULL;
  Java scope = *j;
  j->locals = NULL;
  for (unsigned depth = 0; d && depth < 160; depth++) {
    j->descriptor = d;
    j->owner = d->name;
    j->members = d->members;
    for (Name *a = d->annotations; a; a = a->next) {
      Name *type = annotation_type(j, a->name);
      if (!type || !type->retained || (depth && !type->inherited) ||
          lookup(seen, type->name)) {
        continue;
      }
      declare(j, &seen, type->name, NULL, 0);
      const char *name = binary_name(j, type->name);
      write_word(j,
                 format(j, "%s.annotations.set('%s',() => [", record(j, item), name));
      int count = 0;
      for (Name *use = a; use; use = lookup(use->next, a->name)) {
        if (count++) {
          write_word(j, ",");
        }
        annotation_object(j, use, type);
      }
      write_word(j, "]);");
      if (count > 1 && type->container) {
        Name *container = annotation_type(j, type->container);
        Name *element = container ? lookup(container->members, "value") : NULL;
        size_t n = element ? strlen(element->type) : 0;
        if (!container || !container->retained || n < 3 ||
            element->type[n - 1] != ']' ||
            annotation_type(j, piece(j, element->type, n - 2)) != type) {
          error(j, "invalid repeatable annotation container");
        }
        write_word(j, format(j, "%s.containers.set('%s','%s');", record(j, item),
                             binary_name(j, container->name), name));
      }
    }
    d = d->base ? lookup(j->declared_types, d->base) : NULL;
  }
  j->descriptor = scope.descriptor;
  j->owner = scope.owner;
  j->members = scope.members;
  j->locals = scope.locals;
}

/* The class of a field as a library reads it: its name, or an object of this unit. */
static const char *reflected_kind(Java *j, const char *kind) {
  static const char *const plain[] = {
      "int",     "long",   "short",   "byte",      "char",  "float",  "double",
      "boolean", "String", "Integer", "Boolean",   "Float", "Double", "Long",
      "Object",  "Short",  "Byte",    "Character", NULL};
  if (!kind || !*kind) {
    return NULL;
  }
  size_t n = strlen(kind);
  if (kind[n - 1] == ']') {
    const char *part = reflected_kind(j, piece(j, kind, n - 2));
    return !part           ? NULL
           : *part == '\'' ? format(j, "%.*s[]'", (int)strlen(part) - 1, part)
                           : class_object(j, kind);
  }
  kind = piece(j, kind, strcspn(kind, "<"));
  for (int i = 0; plain[i]; i++) {
    if (!strcmp(kind, plain[i])) {
      return format(j, "'%s'", kind);
    }
  }
  Name *class = class_of(j, kind);
  if (!class) {
    return NULL;
  }
  return class->prefix ? format(j, "'%s'", class->name) : class_object(j, class->name);
}

/* What libGDX takes for the class of the elements of a field of KIND: the values of an
 * ObjectMap or a Map of the JDK, else its first type argument. */
static const char *held_kind(Java *j, const char *kind) {
  size_t n = strcspn(kind, "<");
  const char *first = kind_argument(j, kind, 0), *second = kind_argument(j, kind, 1);
  int maps = second && n >= 3 && !strncmp(kind + n - 3, "Map", 3) &&
             (n < 8 || strncmp(kind + n - 8, "ArrayMap", 8));
  return maps ? second : first;
}

/* The names of all supertypes of KIND, each in quotes. */
static const char *parent_names(Java *j, const char *kind, const char *names,
                                unsigned depth) {
  Name *class = class_of(j, kind);
  if (!class || depth > 60) {
    return names;
  }
  const char *base = class->base ? seen_kind(j, class, class->base) : NULL;
  if (base) {
    names =
        format(j, "%s'%s',", names, binary_name(j, piece(j, base, strcspn(base, "<"))));
    names = parent_names(j, base, names, depth + 1);
  }
  for (Name *i = class->interfaces; i; i = i->next) {
    const char *kind = seen_kind(j, class, i->name);
    names =
        format(j, "%s'%s',", names, binary_name(j, piece(j, kind, strcspn(kind, "<"))));
    names = parent_names(j, kind, names, depth + 1);
  }
  return names;
}

/* NAMES with every supertype of SDK, a class of the JDK, that is not in them yet. */
static const char *sdk_parents(Java *j, const SdkType *sdk, const char *names,
                               unsigned depth) {
  for (const char *at = sdk ? sdk->parents : NULL; at && *at && depth < 60;) {
    size_t n = strcspn(at, ",");
    const SdkType *parent = n ? sdk_type_info(j, piece(j, at, n)) : NULL;
    at += n + (at[n] == ',');
    if (!parent) {
      continue;
    }
    const char *name = format(j, "'%s',", parent->binary);
    if (!strstr(names, name)) {
      names = format(j, "%s%s", names, name);
    }
    names = sdk_parents(j, parent, names, depth + 1);
  }
  return names;
}

/* Those of the class KIND of a source, and of the classes of the JDK among them. */
static const char *all_parents(Java *j, const char *kind) {
  const char *names = parent_names(j, kind, "", 0);
  const char *all = sdk_parents(j, described_class(j, binary_name(j, kind)), names, 0);
  for (const char *at = names; *at; at += strcspn(at, ",") + 1) {
    const char *name = piece(j, at + 1, strcspn(at, ",") - 2);
    all = sdk_parents(j, described_class(j, name), all, 0);
  }
  return all;
}

/* The same for a class of the JDK, and its superclass. */
static int describe_parents(Java *j, Name *item) {
  const SdkType *sdk =
      strchr(item->name, '[') ? NULL : described_class(j, binary_name(j, item->name));
  if (!sdk || !sdk->parents) {
    return 0;
  }
  write_word(
      j, format(j, "%s.parents = [%s];", record(j, item), sdk_parents(j, sdk, "", 0)));
  size_t n = strcspn(sdk->parents, ",");
  if (n) {
    const char *base = piece(j, sdk->parents, n);
    class_object(j, base);
    write_word(j,
               format(j, "%s.parent = '%s';", record(j, item), binary_name(j, base)));
  }
  return 1;
}

/* The name of KIND without type arguments; a type variable is its bound. */
static const char *erased_name(Java *j, const Name *variables, const Name *more,
                               const char *kind) {
  size_t n = strlen(kind);
  if (n > 2 && kind[n - 1] == ']') {
    const char *part = piece(j, kind, n - 2);
    const char *code = primitive_descriptor(part);
    part = erased_name(j, variables, more, part);
    return format(j, code ? "[%s" : *part == '[' ? "[%s" : "[L%s;", code ? code : part);
  }
  kind = piece(j, kind, strcspn(kind, "<"));
  const Name *variable = lookup((Name *)more, kind);
  variable = variable ? variable : lookup((Name *)variables, kind);
  if (variable) {
    return variable->type ? erased_name(j, NULL, NULL, variable->type)
                          : "java.lang.Object";
  }
  if (class_of(j, kind) && !lookup(j->literals, kind) && !class_of(j, kind)->prefix) {
    class_object(j, kind);
  }
  return binary_name(j, kind);
}

static const char *erased_list(Java *j, const Name *class, const Name *method) {
  const char *out = "";
  for (Name *p = method->arguments; p; p = p->next) {
    out = format(j, "%s%s%s", out, *out ? "," : "",
                 erased_name(j, class->parameters, method->parameters, p->type));
  }
  return out;
}

static const char *retained_names(Java *j, const Name *item) {
  const char *out = "";
  for (Name *a = item->annotations; a; a = a->next) {
    Name *type = annotation_type(j, a->name);
    const char *name = type ? binary_name(j, type->name) : NULL;
    if (type && type->retained && !strstr(out, name)) {
      out = format(j, "%s%s%s", out, *out ? "," : "", name);
    }
  }
  return out;
}

/* Where the values of its annotations are: the class and a number of its own. */
static const char *notes_place(Java *j, Name *class, Name *item, int number) {
  return *retained_names(j, item)
             ? format(j, "%s#%d", binary_name(j, class->name), number)
             : "";
}

/* One line for each field, constructor and method that CLASS declares: kind, name,
 * type, modifiers, argument types, annotations, nothing, where it is kept, and where
 * the values of the annotations are. */
static const char *member_rows(Java *j, Name *class) {
  const char *interfaces = "", *rows = "",
             *outer =
                 class->outer ? erased_name(j, NULL, NULL, class->outer->name) : "";
  for (Name *i = class->interfaces; i; i = i->next) {
    interfaces = format(j, "%s%s%s", interfaces, *interfaces ? "," : "",
                        erased_name(j, NULL, NULL, i->name));
  }
  int number = 0;
  for (Name *m = class->members; m; m = m->next) {
    const char *row, *type = m->type ? m->type : "void";
    const char *notes = notes_place(j, class, m, ++number);
    if (class->is_enum && m->is_method &&
        (!strcmp(m->name, "ordinal") || !strcmp(m->name, "name") ||
         !strcmp(m->name, "compareTo"))) {
      continue; /* Methods of java.lang.Enum. */
    }
    if (m->is_method && !strcmp(m->name, "new")) {
      const char *arguments = erased_list(j, class, m);
      row = format(j, "C|||%d|%s%s%s|||%s", m->access + 128 * m->variadic, outer,
                   *outer && *arguments ? "," : "", arguments,
                   same_arity(class, m) ? format(j, "$new %d", m->steps) : "");
    } else if (m->is_method) {
      row = format(j, "M|%s|%s|%d|%s|%s||%s|%s", m->name,
                   erased_name(j, class->parameters, m->parameters, type),
                   m->access + 128 * m->variadic, erased_list(j, class, m),
                   retained_names(j, m), method_slot(j, class, m), notes);
    } else {
      const char *elements = "", *part;
      for (int i = 0; (part = kind_argument(j, type, i)); i++) {
        elements =
            format(j, "%s%s%s", elements, *elements ? "," : "",
                   *part == '?' ? "" : erased_name(j, class->parameters, NULL, part));
      }
      row = format(j, "F|%s|%s|%d|%s|%s||%s|%s", m->name,
                   erased_name(j, class->parameters, NULL, type), m->access, elements,
                   retained_names(j, m), field_storage(j, class, m), notes);
    }
    rows = format(j, "%s\\n%s", row, rows);
  }
  if (!class->constructors && !class->is_interface && !class->is_enum &&
      !class->is_record) {
    rows = format(j, "C|||%d|%s|||\\n%s", class->access & 7, outer, rows);
  }
  return format(j, "T||%s|%d|%s|%s|||%s\\n%s", class->inherited ? "inherited" : "",
                class->access, interfaces, retained_names(j, class),
                notes_place(j, class, class, 0), rows);
}

/* What libGDX asks about a class of the program. */
static void reflect_members(Java *j, Name *item, Name *class) {
  const char *value = class->name;
  Name *around = j->descriptor;
  j->descriptor = class;
  write_word(j, format(j, "%s.members = '%s'; %s.value = () => %s;", record(j, item),
                       member_rows(j, class), record(j, item),
                       class->is_interface ? "null" : value));
  int number = 0;
  for (Name *m = class; m; m = m == class ? class->members : m->next) {
    if (*retained_names(j, m)) {
      write_word(j, format(j, "%s.notes.set('%d',() => (", record(j, item), number));
      annotation_record(j, class, m);
      write_word(j, "));");
    }
    number++;
  }
  j->descriptor = around;
  if (!class->is_interface && !class->is_enum && !class->is_abstract) {
    write_word(
        j,
        format(j,
               class->outer
                   ? "%s.build = (start: string, a: any[]): any => new (%s as "
                     "any)((%s as any).$enclosing = a[0], ...(start ? [start] : []), "
                     "...a.slice(1));"
                   : "%s.build = (start: string, a: any[]): any => new (%s as "
                     "any)(...(start ? [start] : []), ...a);",
               record(j, item), value, value));
  }
}

static int asks(Java *j, const char *name) {
  return strstr(j->original->text, name) != NULL;
}

static int keeps_json(Java *j);
static int library_source(Java *j, const char *file);

/* Whether CLASS is a collection or a map of the Java library with a constructor without
 * parameters. */
static int plain_collection(Java *j, Name *class) {
  if (!class || !class->home || class->is_interface || class->is_abstract ||
      strncmp(binary_name(j, class->name), "java.util.", 10) ||
      (class->constructors && !lookup(class->arities, "0"))) {
    return 0;
  }
  const char *parents = parent_names(j, class->name, "", 0);
  return strstr(parents, "'java.util.Collection'") ||
         strstr(parents, "'java.util.Map'");
}

/* The collections that text written by libGDX can name, and the list for an interface.
 */
static void collection_objects(Java *j) {
  if (!keeps_json(j) || library_source(j, j->original->path)) {
    return;
  }
  for (Name *s = j->spelled->classes; s; s = s->next) {
    if (plain_collection(j, s->library)) {
      class_object(j, s->library->name);
    }
  }
  if (library_reads_any(j) && class_of(j, "java.util.ArrayList")) {
    class_object(j, class_of(j, "java.util.ArrayList")->name);
  }
}

/* What a library needs to create an object of this class and to fill its fields. */
static void reflect_class(Java *j, Name *item) {
  Name *class = strchr(item->name, '[') ? NULL : class_of(j, item->name);
  int asks_parents = asks(j, "getSuperclass") || asks(j, "isAssignableFrom");
  if (!class) {
    if (asks_parents) {
      describe_parents(j, item);
    }
    return;
  }
  /* The frontend describes some classes of the JDK itself, without a source. */
  int written =
      class->home ? own_module(j, class) : lookup(j->units, class->name) != NULL;
  int members = reflects(j) && !class->prefix && !class->is_local && written;
  if (members) {
    reflect_members(j, item, class);
  }
  int extends = !class->prefix && class->base && j->libraries->classes;
  int collection = class->is_interface && keeps_json(j) &&
                   !strncmp(binary_name(j, class->name), "java.util.", 10);
  if ((members || extends || collection || asks_parents) &&
      !describe_parents(j, item)) {
    const char *base = class->base ? seen_kind(j, class, class->base) : "Object";
    base = class->is_interface ? NULL : piece(j, base, strcspn(base, "<"));
    write_word(j, format(j, "%s.parents = [%s];", record(j, item),
                         all_parents(j, item->name)));
    if (base) {
      class_object(j, base);
      write_word(j,
                 format(j, "%s.parent = '%s';", record(j, item), binary_name(j, base)));
    }
  }
  if (class->prefix && class->is_enum && class->type) {
    write_word(j, format(j, "%s.constants = () => %s.values();", record(j, item),
                         library_value(j, class)));
    return;
  }
  int created = j->libraries->classes || java_program(j, j->original->path) > 1 ||
                asks(j, "newInstance");
  if (keeps_json(j) && !own_module(j, class) && plain_collection(j, class)) {
    write_word(j, format(j, "%s.create = () =>", record(j, item)));
    Reread saved =
        reread(j, format(j, "new %s()", binary_name(j, class->name)), j->l.token.start);
    expression(j, NULL);
    resume_source(j, saved);
    write_word(j, ";");
    return;
  }
  if (class->prefix || class->is_interface || class->is_annotation || class->is_local ||
      (class->home && !own_module(j, class)) || (!created && !class->is_enum)) {
    return;
  }
  const char *value = class->name;
  if (!class->home && !written) {
    return;
  }
  if (class->is_enum) {
    write_word(j,
               format(j, "%s.constants = () => %s.values();", record(j, item), value));
    return;
  }
  if (!class->outer && !class->is_record && !class->is_abstract &&
      (!class->constructors || lookup(class->arities, "0"))) {
    write_word(j, format(j, "%s.create = () => new %s();", record(j, item), value));
  }
  const char *fields = "", *elements = "";
  for (Name *owner = class; owner && !owner->prefix;
       owner = owner->base ? class_of(j, seen_kind(j, owner, owner->base)) : NULL) {
    for (Name *m = owner->members; m; m = m->next) {
      const char *type = m->is_method || m->is_static || !m->type
                             ? NULL
                             : seen_kind(j, owner, m->type);
      const char *kind = reflected_kind(j, type);
      if (!kind) {
        continue;
      }
      const char *stored = m->is_field ? field_storage(j, owner, m) : m->name;
      fields = format(j, "%s'%s': %s, ", fields, stored, kind);
      kind = reflected_kind(j, held_kind(j, type));
      if (kind) {
        elements = format(j, "%s'%s': %s, ", elements, stored, kind);
      }
    }
  }
  write_word(j, format(j, "%s.fieldTypes = {%s}; %s.elementTypes = {%s};",
                       record(j, item), fields, record(j, item), elements));
}

/* Describe the classes of this file before the imports are written. The class of a
 * field can add a class whose fields follow. Other files describe their own. */
static void describe_classes(Java *j) {
  collection_objects(j);
  for (int found = 1; found;) {
    found = 0;
    for (Name *item = j->literals; item; item = item->next) {
      if (item->used) {
        continue;
      }
      item->used = found = 1;
      Name *class = strchr(item->name, '[') ? NULL : class_of(j, item->name);
      if (class && class->home && !own_module(j, class) && !class->is_local &&
          java_program(j, class->container)) {
        item->is_static = 1;
        emit_import(j, format(j, "$class$%s as %s", class->name, item->type),
                    class->container, 1);
      } else {
        reflect_class(j, item);
      }
    }
  }
}

static const char *class_form(Java *j, const char *name) {
  Name *class = strchr(name, '[') ? NULL : class_of(j, name);
  return !class                 ? ""
         : class->is_annotation ? "annotation"
         : class->is_interface  ? "interface"
         : class->is_enum       ? "enum"
         : class->is_record     ? "record"
                                : "class";
}

static void emit_class_objects(Java *j) {
  if (!j->literals) {
    return;
  }
  const char *table = library_path(j, "java/lang/ClassTable");
  if (!table) {
    error(j, "the class table of the Java library is missing");
  }
  write_import(j,
               "$JavaClass, $class, $namedClass, $findClass, $forName, $knownClass, "
               "$javaArray, "
               "$isArray, "
               "$getClass, "
               "$checkedStore",
               table, 1);
  int modules = asks(j, "getModule");
  for (Name *item = j->literals; item; item = item->next) {
    if (!item->is_static) {
      visible_annotations(j, item);
    }
    if (modules) {
      write_word(j, format(j, "%s.module = $javaModule;", record(j, item)));
    }
  }
  /* Class literals are usable from static initializers, before the first
   * statement of main. Set their type metadata at construction time. The last
   * literal comes first. All are inserted at once, as a program's text can be long. */
  const char *all = "";
  for (Name *item = j->literals; item; item = item->next) {
    if (item->is_static) {
      continue;
    }
    const char *name = item->binary ? item->binary : binary_name(j, item->name);
    const char *code = primitive_descriptor(item->name);
    const SdkType *sdk = sdk_type_info(j, name);
    if (!sdk) {
      sdk = sdk_type_info(j, item->name);
    }
    if (!sdk && !strncmp(name, "java.util.", 10)) {
      sdk = described_class(j, name);
    }
    const char *test =
        code              ? "false"
        : item->container ? item->container
        : throwable_named(j, item->name)
            ? format(j, "value instanceof Error && %s",
                     caught_test(j, "value", throwable_named(j, item->name)))
        : strchr(item->name, '[')
            ? format(j, "value != null && $getClass(value).name === '%s'", name)
            : type_test(j, !strncmp(item->name, "java.lang.", 10) ? item->name + 10
                                                                  : item->name);
    Name *class = strchr(item->name, '[') ? NULL : class_of(j, item->name);
    if (class && !class->prefix && !class->is_local &&
        java_program(j, j->original->path)) {
      all = format(j, "export const $class$%s = %s; %s", class->name, item->type, all);
    }
    all = format(
        j, "const %s = %s$class('%s',%s,'%s',%d,(value: unknown) => %s,'%s'); %s",
        item->type, library_source(j, j->original->path) ? "/*@__PURE__*/" : "", name,
        item->base, code ? code : "",
        sdk                       ? sdk->modifiers
        : class && !class->prefix ? class->access
                                  : -1,
        test, class_form(j, item->name), all);
  }
  wrap(j, 0, all, "");
  if (modules) {
    module_object(j);
  }
}

/* The library class whose module holds the code of all class objects. */
static void class_table(Java *j) {
  const char *table = library_path(j, "java/lang/ClassTable");
  if (table && !strcmp(table, j->original->path)) {
    wrap(j, 0, class_registry, "");
    wrap(j, 0, class_support,
         ""); /* Errors of the engine and of libraries have no marker. */
  }
}

static int literal_ahead(Java *j) {
  if (j->l.token.kind != TOK_NAME) {
    return 0;
  }
  Lexer l = j->l;
  lex_next(&l);
  while (token_take(&l, "[")) {
    if (!token_take(&l, "]")) {
      return 0;
    }
  }
  return token_take(&l, ".") && token_is(&l, "class");
}

/* The class table is demand-driven. A literal binary name is enough to
 * request a descriptor even when the caller cannot write a class literal. */
static void inspect_class_load(Java *j, Lexer scan) {
  lex_next(&scan);
  if (!token_take(&scan, "(") || scan.token.kind != TOK_STRING) {
    return;
  }
  Token name = scan.token;
  lex_next(&scan);
  if (!token_is(&scan, ")") || strlen(name.text) != name.text_length) {
    return;
  }
  char *canonical = source_text(j->l.source->arena, name.text, name.text_length);
  for (char *c = canonical; *c; c++) {
    if (*c == '$') {
      *c = '.';
    }
  }
  const SdkType *type = sdk_type_info(j, canonical);
  if (type && !strcmp(name.text, type->binary)) {
    class_object(j, type->canonical);
  }
}

/* Ordinary programs that never inspect classes need no per-instance tag. */
static void inspect_selectors(Java *j) {
  /* Only a selector can trigger this scan. Check translated text first,
   * including comments between a dot and a class literal. A possible match
   * still goes through the lexer so strings and comments remain inert. */
  const char *text = j->l.source->text;
  if (!strstr(text, "getClass") && !strstr(text, "forName") &&
      !strstr(text, "loadClass") && !strstr(text, "gc") &&
      !strstr(text, "runFinalization") && !strstr(text, "setOut") &&
      !strchr(text, '\\')) {
    const char *dot = strchr(text, '.');
    if (!dot || !strstr(dot, "class")) {
      return;
    }
  }
  Lexer scan = j->l;
  int selector = 0;
  size_t through = 0;
  while (scan.token.kind != TOK_END) {
    if (token_is(&scan, "getClass") ||
        (selector && (token_is(&scan, "forName") || token_is(&scan, "class")))) {
      j->class_objects = 1;
    }
    if (selector && token_is(&scan, "loadClass")) {
      inspect_class_load(j, scan);
    }
    if (selector && (token_is(&scan, "gc") || token_is(&scan, "runFinalization")) &&
        strstr(text, "finalize")) {
      j->finalization = 1;
    }
    selector = token_is(&scan, ".");
    if (!selector && scan.at >= through) {
      size_t at = next_mark(j, scan.at, 1);
      if (at < scan.source->length && text[at] == '.') {
        /* A decimal point may belong to a number. Resume at a whitespace
         * boundary before it, then lex normally through the dot. */
        through = at + 1;
        while (at > scan.at && !strchr(" \t\r\n", text[at - 1])) {
          at--;
        }
      }
      scan.at = at;
    }
    lex_next(&scan);
  }
}

/* The enumeration of the constant written since START, which can have a class of its
 * own inside that. */
static const char *declaring_class(Java *j, size_t start) {
  expect(j, "(");
  expect(j, ")");
  class_object(j, "String");
  wrap(j, start,
       "((c: $JavaClass) => { const at = c.name.lastIndexOf('$') + 1, code = at ? "
       "c.name.charCodeAt(at) : 0; return code >= 48 && code < 58 ? "
       "$knownClass(c.name.substring(0, at - 1)) : c; })($getClass(",
       "))");
  return "Class";
}

/* The class of the value written since START. With FIXED its type alone tells it, as
 * it does for a number. */
static const char *object_class(Java *j, size_t start, const char *kind, int fixed) {
  expect(j, "(");
  expect(j, ")");
  if (throwable_named(j, kind)) {
    class_object(j, "String");
    wrap(j, start, "$namedClass($errorClass(", "))");
    return "Class";
  }
  if (fixed || (unboxed_kind(j, kind) && strcmp(kind, "String"))) {
    wrap(j, start,
         "((v: unknown, c: $JavaClass) => { if (v === null) throw new "
         "Error('NullPointerException'); return c; })(",
         format(j, ", %s)", class_object(j, kind)));
    return "Class";
  }
  class_object(j, "String");
  for (size_t i = 0; i < sizeof box_names / sizeof *box_names; i++) {
    if (any_kind(j, kind) || !strcmp(kind, "Number") ||
        !strcmp(box_names[i][0], "Boolean") ||
        (big_longs(j) && !strcmp(box_names[i][0], "Long"))) {
      class_object(j, box_names[i][0]);
    }
  }
  wrap(j, start, "$getClass(", ")");
  return "Class";
}

/* The type of a method of java.lang.Class: "=" is the class that it stands for. */
static const char *class_answer(const char *kind, const char *name) {
  static const char *const answers[][2] = {
      {"getName", "String"},          {"getSimpleName", "String"},
      {"getTypeName", "String"},      {"getPackageName", "String"},
      {"getCanonicalName", "String"}, {"toString", "String"},
      {"descriptorString", "String"}, {"isInterface", "boolean"},
      {"isArray", "boolean"},         {"isPrimitive", "boolean"},
      {"isEnum", "boolean"},          {"isRecord", "boolean"},
      {"isInstance", "boolean"},      {"isAssignableFrom", "boolean"},
      {"getComponentType", "Class"},  {"componentType", "Class"},
      {"getSuperclass", "Class"},     {"cast", "="},
      {"newInstance", "="},           {"getEnumConstants", "=[]"}};
  if (strcmp(kind, "Class") && strncmp(kind, "Class<", 6)) {
    return NULL;
  }
  for (unsigned i = 0; i < sizeof answers / sizeof *answers; i++) {
    if (!strcmp(name, answers[i][0])) {
      return answers[i][1];
    }
  }
  return NULL;
}

static const char *ask_class(Java *j, size_t start, const char *kind, const char *name,
                             const char *answer) {
  write_word(j, format(j, ".%s", name));
  arguments(j);
  if (*answer != '=') {
    return answer;
  }
  const char *made = kind_argument(j, kind, 0);
  made = made && *made != '?' ? made : "Object";
  wrap(j, start, "(", format(j, " as %s%s)", mapped_type(j, made), answer + 1));
  return format(j, "%s%s", made, answer + 1);
}
