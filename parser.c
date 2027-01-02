/* Java declarations and expressions use the common class and expression
 * lowering. The intermediate syntax lives only in the compiler arena. */
#include "parser.h"
#include "../../shared/jvm/jvm.h"
#include "../../core/language.h"
#include "../typescript/parser.h"
#include "../../../platform/files.h"
#include <errno.h>
#include <math.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include "assignment.h"

static int java_symbol(Source *source, Token *token) {
  const char *p = source->text;
  size_t i = token->start, n = source->length;
  if (i + 1 < n && p[i] == '-' && p[i + 1] == '>') {
    token->kind = TOK_OPERATOR;
    token->text = "->";
    token->text_length = 2;
    token->end = i + 2;
    return 1;
  }
  if (i + 2 >= n || memcmp(p + i, "\"\"\"", 3)) {
    return 0;
  }
  size_t start = i + 3;
  i = start;
  while (i + 2 < n && memcmp(p + i, "\"\"\"", 3)) {
    i += p[i] == '\\' ? 2 : 1;
  }
  if (i + 2 >= n) {
    source_error(source, start, "unterminated Java text block");
  }
  token->kind = TOK_STRING;
  token->text_length = i - start;
  token->text = source_text(source->arena, p + start, token->text_length);
  token->end = i + 3;
  return 1;
}

static const LexerRules java_lexer_rules = {
    .symbol = java_symbol, .allow_leading_zero = 1, .binary_exponents = 1};

typedef struct JavaModule JavaModule;

typedef struct Deferred {
  struct Deferred *next;
  Lexer start, end;
  struct Name *nested;
  int written, is_default;
} Deferred;

struct Java;

typedef struct Name {
  struct Name *next;
  struct NameIndex *index;
  uint32_t unindexed; /* The names from here to the next one with an index. */
  const char *name, *type;
  int is_static;
  const char *parameter, *signature, *overload, *thrown;
  const char *reached; /* The property of a library for more than one method. */
  struct Name *functional, *members, *parameters, *arguments;
  const char *base;
  int constructors, is_interface, is_final, is_record, is_method;
  int implied; /* A record whose source leaves out the constructor of its components. */
  int calls_replaceable; /* A bound class whose constructor calls its own methods. */
  const char *encloser;  /* The bound class whose instance a bound inner class has. */
  const char *hidden; /* The names of a bound class's fields that programs can't see. */
  int arity, by_arity, nullable_array, synth_painter;
  struct Name *arities;
  int lazy, steps;
  int is_constant, written, started, late_count; /* See late_statics.h. */
  struct Name *late_names;
  struct Name *components, *permitted, *nested, *outer, *captures;
  struct Name *inner; /* Its classes, known before their own bodies are read. */
  const char *simple, *binary; /* BINARY names a local class as the JDK does. */
  Deferred *body, *deferred,
      *starts; /* Delayed members, and each constructor's name. */
  struct Name *annotations;
  int is_annotation, retained, inherited;
  const char *container;
  Lexer *given; /* What an annotation says, or the default of its element. */
  /* Classes and members that members.h can type. */
  struct Name *library, *interfaces, *slots, *needs, *declaring, *original;
  const char *prefix, *rows; /* Package and unread members of a library class. */
  struct Java *home;         /* The other source file that declares this class. */
  int is_enum, is_abstract, used, variadic, spread;
  struct Name *lexical; /* The class whose body declares this one. */
  struct Name *around;  /* The type parameters in force where it is declared. */
  int takes_arguments;  /* A nested class with type parameters of its own. */
  int is_local, captures_self, delegates, is_field, is_default, is_private;
  int access; /* The modifiers as java.lang.reflect.Modifier numbers them. */
  const char *generics, *slot; /* SLOT is the property that holds a method. */
  /* See start_order.h: called names, the calls of the bodies, the initializers. */
  struct Name *startup, *static_names;
  const char *bodies;
  int start_order, stages;
  unsigned self;
} Name;

typedef struct Reference {
  struct Reference *next;
  Token token;
  int runtime;
} Reference;

typedef struct {
  size_t start, end, original_end;
} UnicodeEscape;

/* Epoch-only Instant consumers need no civil-time enums or zone tables. */
enum { JAVA_EPOCH_INSTANT = 128 };

/* Tables that a source and the sources it names share. */
typedef struct {
  Name *classes, *files, *packages, *sources;
  int scanned;
} Libraries;

/* What one source calls the classes of libraries and other sources. */
typedef struct {
  Name *classes, *resolved;
} Spellings;

typedef struct Java {
  Lexer l;
  Frontend *frontend;
  Source *normalized;
  const uint32_t *source_marks;
  Token last;
  char *buffer;
  size_t length, capacity, consumed;
  const char *owner, *entry, *view, *result, *package;
  Name *members, *locals, *declared_types, *type_parameters;
  Name *bound_types, *local_names;
  Name *outside_types; /* Classes that other languages write, without Java types. */
  int outside_call;
  Name *needed; /* Modules that run because a member works only with them. */
  Name *units;
  Libraries *libraries;
  Spellings *spelled;
  int float_text, grids, boxes, longs, system, error_text, error_members, own_errors,
      prints;
  int comparisons, comparators, formats, console;
  size_t helpers;             /* The length of the text put before the program. */
  int library_sources;        /* 1: java.util comes from library/, 2: it does not. */
  const char *library_folder; /* Where the Java source of java.util is. */
  int loops;                  /* Uses $each() or $eachRemaining(). */
  struct JavaFile *group;     /* The files that this module joins, see file_groups.h. */
  Name *group_imports, *bound_imports;
  Name *own_names; /* The simple names of the classes of this source. */
  Name *last_class, *chosen;
  Reference *references;
  JvmEnum *sdk_enums;
  Name *sdk_objects, *imports, *static_imports, *patterns, *qualified;
  int access, abstract, is_final, is_native, is_private, in_switch, in_constructor,
      char_sequences;
  int synchronized, monitors, threads;
  int ending;              /* Runs something at the end of the program. */
  Name *natives;           /* Native methods of library/, which host.c has. */
  int reads_arguments;     /* A main method names its parameter. */
  int other_main;          /* A method named main cannot start the program. */
  int long_calls;          /* Static methods of Long for big longs. */
  int big_longs;           /* 2 if values of long may be big integers, 1 if not. */
  struct Element *element; /* The element that an operator is going to change. */
  int keeps_element;       /* ++ or -- before an operand. */
  size_t updates;          /* One more than where a for loop's last part starts. */
  int elements, new_arrays, divides, chars, catches;
  size_t loose_dot;    /* Where the name starts of a library method for any receiver. */
  size_t field_end;    /* Where a field of a bound library ends. */
  const char *factory; /* The static method that a library has for a constructor. */
  Name *descriptor, *literals, *annotations;
  int in_instance;         /* Inside a method or constructor with an instance. */
  int declares_annotation; /* The modifiers ended with the sign of @interface. */
  Name *import_aliases;
  struct LateField *late_fields; /* See late_statics.h. */
  Name *nested_imports; /* Classes inside a class of another file, by their names. */
  Name *android_actions, *android_emitted, *android_listeners, *android_types,
      *android_qualified;
  int math_calls;
  int big_numbers, integers, plain_texts;
  const char *constructor_first;
  int logging;
  int xml_transform;
  int naming;
  int character_data;
  int midi;
  int image_stream;
  int image_param;
  int serial_rows;
  Name *caught_types; /* The errors that catch clauses name. */
  Name *callee;       /* The method that the last call means. */
  int shows_frames;
  Name *texts;        /* The functions of texts.ts that this module calls. */
  Name *frames;       /* See frames.h. */
  const char *method; /* The method that holds the next lambda. */
  int lambdas;
  int closes;  /* Has a try that closes its resources. */
  int appends; /* Calls append of any Appendable. */
  int streams; /* The helpers for streams that it needs, see streams.h. */
  int locales;
  int scan;
  int text_format;
  int xml_stax;
  int xml_stax_io;
  int xml_sax;
  int xml_dom, dom_css, dom_html;
  Name *html_elements;
  int xml_data;
  int xml_path;
  int swing_text;
  int styled;
  int awt;
  int factories, entry_order;
  int bits;
  int hex_format;
  unsigned gatt_modes, health_units, health_goals, graphics, rfc822, sparse,
      rs_matrices, half, rs_packer, style_spans, speech;
  int bluetooth_address, view_size, icu_versions, icu_unit_type, text_utils;
  Name *icu_units, *rs_vectors, *paper_sizes;
  int print_geometry, segments, spans, goal_bases, exercises, health_samples;
  int java_text;
  int objects;
  int network_values;
  int priority;
  int management;
  int wrappers, kind_text, array_functions;
  struct Arms *arms;
  size_t whole;    /* After the start of the expression that has the type EXPECTED. */
  int open_lambda; /* No type but the lambda itself shows what the next lambda gives. */
  int futures;
  int synchronizers;
  int multi_ui, synth;
  Name *source_nodes;
  int functions, awt_multicast, awt_adapters, text_hits, source_visitors;
  int io_errors, detail_errors, diagnostics;
  int copies; /* super.clone() of Object. */
  int pipelines, util_errors, sql_errors, rows, trees, arrays, buffers, sequences, maps,
      vectors, geometry, calendar, swing, atomics, printing, images, rasters, samples,
      data_buffers, amounts, events, builders, class_objects, library_member,
      variable_result, lambda_result, stream_entries, file_entries, library_values,
      library_locales, throwables, typed_catches, services, finalization, in_main;
  JavaModule *module, *modules;
  const char *lambda_throws, *expected;
  const char *written, *returned; /* The kinds of the last value and of a lambda. */
  Source *original;
  UnicodeEscape *escapes;
  size_t escape_count;
  unsigned numeric;
  unsigned serial;
  unsigned depth;
} Java;

static void error(Java *j, const char *message) {
  source_error(j->l.source, j->l.token.start, "Java: %s near '%s'", message,
               j->l.token.text);
}

static const char *format(Java *j, const char *pattern, ...) {
  va_list args, copy;
  va_start(args, pattern);
  va_copy(copy, args);
  int length = vsnprintf(NULL, 0, pattern, args);
  va_end(args);
  if (length < 0) {
    error(j, "cannot format Java declaration");
  }
  char *result = source_alloc(j->l.source->arena, (size_t)length + 1);
  vsnprintf(result, (size_t)length + 1, pattern, copy);
  va_end(copy);
  return result;
}

/* Between escapes the two byte offsets differ by a constant. Every byte
 * of a translated code point maps to the original backslash. */
static size_t original_offset(const Java *j, size_t pos) {
  size_t lo = 0, hi = j->escape_count;
  while (lo < hi) {
    size_t mid = lo + (hi - lo) / 2;
    if (j->escapes[mid].end <= pos) {
      lo = mid + 1;
    } else {
      hi = mid;
    }
  }
  if (lo < j->escape_count && j->escapes[lo].start < pos) {
    pos = j->escapes[lo].start;
  }
  return lo ? j->escapes[lo - 1].original_end + (pos - j->escapes[lo - 1].end) : pos;
}

static void append(Java *j, const char *text, size_t n) {
  if (j->normalized && n && *text != ' ' && *text != '\n') {
    Arena *arena = j->original->arena;
    size_t origin = text == j->last.text ? j->last.start : j->l.token.start;
    origin = original_offset(j, origin);
    SourcePosition *prev = arena->positions;
    if (!prev || prev->generated != j->normalized || prev->origin != origin) {
      if (prev && prev->generated == j->normalized && prev->original == j->original &&
          (!prev->earlier || prev->earlier->count < SOURCE_EARLIER_POINTS)) {
        if (!prev->earlier) {
          prev->earlier = source_alloc(arena, sizeof *prev->earlier);
        }
        SourcePoints *block = prev->earlier;
        block->points[block->count++] = (SourcePoint){prev->offset, prev->origin};
        prev->offset = j->length;
        prev->origin = origin;
      } else {
        SourcePosition *position = source_alloc(arena, sizeof *position);
        *position =
            (SourcePosition){prev, j->normalized, j->original, j->length, origin, NULL};
        arena->positions = position;
      }
    }
  }
  if (n >= SIZE_MAX - j->length) {
    zx_error("Java source too large");
  }
  if (j->length + n + 1 > j->capacity) {
    size_t needed = j->length + n + 1;
    j->capacity = needed > SIZE_MAX / 2 ? needed : needed * 2;
    char *p = source_alloc(j->l.source->arena, j->capacity);
    if (j->length) {
      memcpy(p, j->buffer, j->length);
    }
    j->buffer = p;
  }
  memcpy(j->buffer + j->length, text, n);
  j->length += n;
  j->buffer[j->length] = 0;
}

static void write_word(Java *j, const char *word) {
  append(j, word, strlen(word));
  append(j, " ", 1);
}

static void next(Java *j) {
  j->last = j->l.token;
  lex_next(&j->l);
  /* Preserve source lines through removed modifiers, comments and imports. */
  while (j->consumed < j->l.token.start) {
    if (j->l.source->text[j->consumed++] == '\n') {
      append(j, "\n", 1);
    }
  }
}

static int take(Java *j, const char *word) {
  if (!token_is(&j->l, word)) {
    return 0;
  }
  next(j);
  return 1;
}

static void expect(Java *j, const char *word) {
  if (!take(j, word)) {
    source_error(j->l.source, j->l.token.start, "Java: expected '%s'", word);
  }
}

static const char *identifier(Java *j) {
  if (j->l.token.kind != TOK_NAME) {
    error(j, "expected an identifier");
  }
  const char *name = j->l.token.text;
  next(j);
  return name;
}

static int after(Java *j, const char *token) {
  Lexer look = j->l;
  lex_next(&look);
  return token_is(&look, token);
}

/* "record" is an ordinary name unless the name of a class follows. */
static int names_class(const Lexer *look) {
  Lexer next = *look;
  return token_is(look, "class") || token_is(look, "interface") ||
         token_is(look, "enum") ||
         (token_take(&next, "record") && next.token.kind == TOK_NAME);
}

/* A table of the names from FIRST to LAST, for a list that is long enough to need one.
 * A program can import hundreds of types, and nearly every word may name one. */
typedef struct NameIndex {
  Name *first, *last;
  uint32_t mask;
  Name *slots[];
} NameIndex;

enum { UNINDEXED_NAMES = 16 };

static uint32_t name_hash(const char *name) {
  uint32_t hash = 2166136261u;
  for (; *name; name++) {
    hash = (hash ^ (unsigned char)*name) * 16777619u;
  }
  return hash ^ hash >> 15;
}

static Name **name_slot(NameIndex *index, const char *key) {
  uint32_t at = name_hash(key) & index->mask;
  while (index->slots[at] && strcmp(index->slots[at]->name, key)) {
    at = (at + 1) & index->mask;
  }
  return &index->slots[at];
}

static Name *lookup(Name *names, const char *key) {
  for (; names; names = names->next) {
    /* A copied name brings along an index that belongs to the original. */
    if (names->index && names->index->first == names) {
      Name *found = *name_slot(names->index, key);
      if (found) {
        return found;
      }
      names = names->index->last; /* Later names may have been added to the end. */
    } else if (!strcmp(names->name, key)) {
      return names;
    }
  }
  return NULL;
}

static void index_names(Java *j, Name *first) {
  uint32_t count = 0, size = 64;
  for (Name *n = first; n; n = n->next) {
    count++;
  }
  /* The part without an index may grow with the list, or a table for every few names
   * would take more memory than the names. */
  if (first->unindexed < count / 128) {
    return;
  }
  while (size < count * 2) {
    size *= 2;
  }
  NameIndex *index =
      source_alloc(j->l.source->arena, sizeof *index + size * sizeof(Name *));
  index->first = first;
  index->mask = size - 1;
  for (Name *n = first; n; n = n->next) {
    Name **slot = name_slot(index, n->name);
    if (!*slot) {
      *slot = n; /* The first of several names hides the others. */
    }
    index->last = n;
  }
  first->index = index;
  first->unindexed = 0;
}

static void declare(Java *j, Name **names, const char *name, const char *type,
                    int is_static) {
  Name *n = source_alloc(j->l.source->arena, sizeof *n);
  *n = (Name){.next = *names, .name = name, .type = type, .is_static = is_static};
  *names = n;
  n->unindexed = n->next ? n->next->unindexed + 1 : 1;
  if (n->unindexed % UNINDEXED_NAMES == 0) {
    index_names(j, n);
  }
}

/* TypeScript reserves words that Java programs use as names. */
static int reserved_word(const char *name) {
  static const char *const words[] = {"arguments", "await",  "debugger",  "delete",
                                      "eval",      "export", "function",  "in",
                                      "let",       "typeof", "undefined", "with"};
  for (size_t i = 0; i < sizeof words / sizeof *words; i++) {
    if (!strcmp(name, words[i])) {
      return 1;
    }
  }
  return 0;
}

/* Declare a variable and return its name in the generated source. */
static const char *declare_local(Java *j, const char *name, const char *kind) {
  declare(j, &j->locals, name, kind, 0);
  if (reserved_word(name) || lookup(j->declared_types, name)) {
    j->locals->base = format(j, "$local%u", ++j->serial);
    return j->locals->base;
  }
  return name;
}

static void expression(Java *j, const char *target);
static void wrap(Java *j, size_t start, const char *prefix, const char *suffix);
#include "swing_synth.h"
#include "android_sdk.h"
#include "android_styles.h"
#include "android_speech.h"
#include "android_segments.h"
#include "android_sparse.h"
#include "rs_vectors.h"
#include "rs_matrices.h"
#include "rs_field_packer.h"

/* A field and the methods of a class may have the same name. */
static Name *named_member(Name *members, const char *name, int method) {
  Name *first = lookup(members, name), *found = first;
  while (found && !found->is_method != !method) {
    found = lookup(found->next, name);
  }
  return found ? found : first;
}

/* The property of a member that is used with or without a call. */
static const char *property(const Name *member, const char *name, int call) {
  return member && member->base && !member->is_method == !call ? member->base : name;
}

static const char *field_storage(Java *j, Name *class, const Name *field);
static const char *method_slot(Java *j, Name *class, Name *method);
static const char *type_test(Java *j, const char *name);
static const char *tested_function(Java *j, const char *name);
static int tests_functions(Java *j);
static void lambda_defaults(Java *j, const char *kind);
static const char *unboxed_kind(Java *j, const char *kind);
static const char *interface_call(Java *j);
static int error_kind(Java *j, const char *kind);
static const char *caught_member(Java *j, size_t start, const char *name);
static const char *throwable_base(Java *j, Name *class, int *direct);
static const char *throwable_named(Java *j, const char *kind);
static const char *caught_test(Java *j, const char *error, const char *name);
static const char *class_object(Java *j, const char *name);
static const char *binary_name(Java *j, const char *name);
static int java_program(Java *j, const char *file);
static int opens_addresses(Java *j);
static int program_needs_big_longs(Java *j);
static int needs_big_longs(Java *j, Source *source, int library);
static int big_longs(Java *j);
static void use_wrappers(Java *j);
static void convert(Java *j, size_t start, const char *target, const char *from);
static int any_kind(Java *j, const char *kind);
static void long_literal_text(Java *j, const char *text);
static int reflects(Java *j);
static int same_arity(const Name *class, const Name *constructor);
static int tests_arrays(Java *j);
static int several_catches(Java *j);
static void catch_clauses(Java *j);
static void callback_annotation(Java *j, const char *name);
static void load_library(Java *j, const char *directory);
static Name *library_class(Java *j, const char *name);
static int readable(const char *path);
static void name_in_type(Java *j, Name *class);
static const char *library_name(Java *j, Name *class);
static const char *library_value(Java *j, Name *class);
static const char *library_storage(Java *j, Name *class, const char *kind);
static const char *raw_arguments(Java *j, const Name *class, const char *out);
static const char *loop_method(Java *j, size_t start, const char *kind,
                               const char *name);
static Java *source_file(Java *j, const char *file);
static int functional_object(Java *j, const char *target, const char *kind);
static const char *library_name(Java *j, Name *class);
static const char *typed_arguments(Java *j, const char *out, const char *kind);
static const char *nested_class(Java *j, Name *class, const char *name, unsigned depth);
static const char *inner_class(Java *j, Name *class, const char *name, Name **inner);
static Name *class_of(Java *j, const char *kind);
static int shipped_kind(Java *j, const char *kind);
static Name *import_library(Java *j, Name *class, const char *simple);
static Name *members_of(Java *j, Name *class);
static void library_imports(Java *j);
static int nested_source(Java *j);
static int construct(Java *j, const char *kind, const char *instance);
static const char *enclosing_argument(Java *j, Name *class, const char *instance);
static const char *object_class(Java *, size_t, const char *, int);
static void unicode_input(Java *j);
static void explicit_types(Java *j);
static void inner_annotations(Java *j);
static int names_file(Java *j, const char *class);

#include "module_info.h"

#include "../../shared/jvm/source_import.h"

static int program_binds(Java *j);
static int jdk_dates(Java *j);
static const char *pipeline_kind(const char *owner);
static const char *monitor_call(Java *j, const char *name);
static const char *native_body(Java *j, const char *name);
static const char *native_call(Java *j, const char *name);
static const char *run_main(Java *j, const char *owner);
static const char *exit_call(Java *j);
static void language_import(Java *j, const char *name, const char *alias);
static int sets_streams(Java *j);
static int shows_frames(Java *j);
static void record_frame(Java *j, size_t start, const char *name);

/* The helpers in streams.h. */
enum { STREAM_VIEWS = 1, STREAM_OCTETS = 2 };

static int body_names(Java *j, size_t start, const char *name);
static int name_character(char c);

#include "library_sources.h"

static char *source_import(Java *j, const char *name, size_t at) {
  Source *source = j->l.source;
  name = shipped_class(j, name);
  if (*name == '$') {
    const char *shipped = library_file(j, name + 1);
    return source_text(source->arena, shipped, strlen(shipped));
  }
  if (!strncmp(name, "java.nio.", 9) && library_class(j, name)) {
    return NULL; /* The library beside this file gives way to the one of the program. */
  }
  char *file = jvm_java_path(source, j->package, name);
  if (!file) {
    return NULL;
  }
  HostFileInfo status;
  if (host_stat(file, 1, &status) || status.kind != HOST_FILE) {
    const char *external = module_source(j, name);
    if (!external) {
      return NULL;
    }
    file = source_text(source->arena, external, strlen(external));
  }
  jvm_check_package(j->frontend, source, file, name, at);
  return file;
}

/* import Outer.Inner: the file of Outer is read at the first use of Inner, since files
 * may import each other. */
static int nested_import(Java *j, const char *name, const char *simple, size_t at) {
  if (!strncmp(name, "java", 4) || source_import(j, name, at)) {
    return 0;
  }
  char *outer = source_text(j->l.source->arena, name, strlen(name)), *dot;
  const char *inner = NULL;
  while ((dot = strrchr(outer, '.')) != NULL) {
    inner = inner ? format(j, "%s$%s", dot + 1, inner) : dot + 1;
    *dot = 0;
    const char *last = strrchr(outer, '.');
    if (!last || last[1] < 'A' || last[1] > 'Z') {
      return 0;
    }
    const char *file = source_import(j, outer, at);
    if (file) {
      declare(j, &j->nested_imports, simple, format(j, "%s$%s", last + 1, inner), 0);
      j->nested_imports->container = file;
      return 1;
    }
  }
  return 0;
}

static int imported_nested(Java *j);
static void new_thread(Java *j);
static void name_nested(Java *j, const char *nested);

static void write_import(Java *j, const char *simple, const char *target, int runtime) {
  size_t length = strlen(target);
  int types = !runtime || (length >= 5 && !strcmp(target + length - 5, ".d.ts"));
  write_word(j, types ? "import type {" : "import {");
  write_word(j, simple);
  write_word(j, "} from");
  append(j, "\"", 1);
  for (const char *s = target; *s; ++s) {
    if (*s == '\\' || *s == '"') {
      append(j, "\\", 1);
    }
    append(j, s, 1);
  }
  write_word(j, "\";");
}

static void emit_import(Java *j, const char *simple, const char *target, int runtime);
static int same_group(Java *j, const char *file);

/* Defer lookup until all top-level types in this compilation unit are known.
 * A signature needs the sibling declaration without embedding that version of
 * the class in a separately compiled client. A value use in either order
 * upgrades the import so constructors and static members remain executable. */
static void reference(Java *j, int runtime) {
  Token token = j->l.token;
  if (!j->normalized || !strncmp(token.text, "$$", 2) ||
      lookup(j->declared_types, token.text) || token_is(&j->l, "int") ||
      token_is(&j->l, "float") || token_is(&j->l, "double") ||
      token_is(&j->l, "boolean") || token_is(&j->l, "void") ||
      token_is(&j->l, "this") || token_is(&j->l, "super")) {
    return;
  }
  for (Reference *r = j->references; r; r = r->next) {
    if (!strcmp(r->token.text, token.text)) {
      r->runtime |= runtime;
      return;
    }
  }
  Reference *r = source_alloc(j->l.source->arena, sizeof *r);
  *r = (Reference){j->references, token, runtime};
  j->references = r;
}

static int sdk_package(Lexer *l) {
  return token_is(l, "android") || token_is(l, "java") || token_is(l, "javax") ||
         token_is(l, "org");
}

/* A nested type can share its simple name with another callback. Use the
 * longest bound name and leave subsequent field selectors for the caller. */
static int qualified_callback(Java *j) {
  if (!j->android_qualified || !sdk_package(&j->l) ||
      lookup(j->locals, j->l.token.text) || lookup(j->members, j->l.token.text) ||
      lookup(j->declared_types, j->l.token.text)) {
    return 0;
  }
  Lexer look = j->l;
  const char *name = look.token.text;
  Name *match = NULL;
  size_t end = 0;
  lex_next(&look);
  while (token_take(&look, ".") && look.token.kind == TOK_NAME) {
    name = format(j, "%s.%s", name, look.token.text);
    if (strlen(name) > 512) {
      break;
    }
    Name *candidate = lookup(j->android_qualified, name);
    if (candidate) {
      match = candidate;
      end = look.token.start;
    }
    lex_next(&look);
  }
  if (!match) {
    return 0;
  }
  while (j->l.token.start < end) {
    next(j);
  }
  j->l.token.text = match->type;
  return 1;
}

/* Lets this file use the class that QUALIFIED names, if its source is there, and gives
 * its name here. That is an alias if SIMPLE already means another class. */
static const char *declare_qualified(Java *j, const char *qualified,
                                     const char *simple) {
  const char *file = source_import(j, qualified, j->l.token.start);
  if (!file) {
    return NULL;
  }
  Name *known = lookup(j->declared_types, simple);
  /* A class of the program can have the same name. */
  if (known ? !known->type || strcmp(known->type + (*known->type == '$'), qualified)
            : lookup(j->units, simple) != NULL) {
    Name *class = lookup(source_file(j, file)->units, simple);
    if (!class) {
      error(j, "ambiguous qualified source name");
    }
    return library_value(j, class);
  }
  if (!known) {
    if (!lookup(j->qualified, simple)) {
      declare(j, &j->qualified, simple, file, 0);
    }
    declare(j, &j->declared_types, simple, shipped_class(j, qualified), 0);
    /* An earlier mention can have found that the name has no class. */
    Name *resolved = j->spelled ? lookup(j->spelled->resolved, simple) : NULL;
    if (resolved && !resolved->library) {
      resolved->library = lookup(source_file(j, file)->units, simple);
    }
  }
  return simple;
}

/* A qualified source name may be followed by a field or method selector.
 * Only consume a package prefix if a matching Java source unit exists. */
static void qualify(Java *j) {
  if (qualified_callback(j)) {
    return;
  }
  /* The classes of java.lang are imported everywhere. */
  if (token_is(&j->l, "java") && after(j, ".") && !lookup(j->locals, "java")) {
    Lexer look = j->l;
    lex_next(&look);
    lex_next(&look);
    if (token_is(&look, "lang")) {
      lex_next(&look);
      lex_next(&look);
      /* Nested classes, constants and class objects keep the full name. */
      Lexer member = look;
      lex_next(&member);
      int whole = token_take(&member, ".") && member.token.kind == TOK_NAME &&
                  ((*member.token.text >= 'A' && *member.token.text <= 'Z') ||
                   token_is(&member, "class"));
      if (!whole && look.token.kind == TOK_NAME && *look.token.text >= 'A' &&
          *look.token.text <= 'Z' && !lookup(j->declared_types, look.token.text)) {
        while (j->l.token.start < look.token.start) {
          next(j);
        }
      }
    }
  }
  if (j->l.token.kind == TOK_NAME) {
    Name *owner = lookup(j->declared_types, j->l.token.text);
    /* Resolve every declared level, e.g. ExerciseRoute.Location.Builder,
     * leaving a following method or field untouched. */
    Name *part = owner;
    int imported = imported_nested(j);
    if ((after(j, ".") && nested_source(j)) || imported) {
      return;
    }
    while (part && (part->nested || part->library) && after(j, ".")) {
      Lexer look = j->l;
      lex_next(&look);
      lex_next(&look);
      const char *alias =
          part->library ? nested_class(j, part->library, look.token.text, 0) : NULL;
      Name *child = alias ? lookup(j->declared_types, alias)
                          : lookup(part->nested, look.token.text);
      if (!child) {
        break;
      }
      next(j);
      next(j);
      j->l.token.text = alias ? alias : child->type;
      part = child;
    }
    if (part != owner) {
      return;
    }
    const char *name = j->l.token.text;
    const Name *field = named_member(j->members, name, 0);
    if (j->descriptor && !lookup(j->locals, name) && (!field || field->is_method)) {
      for (Name *class = j->descriptor; class; class = class->lexical) {
        Name *unread;
        const char *nested = inner_class(j, class, name, &unread);
        if (nested) {
          name_nested(j, nested);
          return;
        }
      }
    }
  }
  if (!j->normalized || j->l.token.kind != TOK_NAME || !after(j, ".") ||
      lookup(j->locals, j->l.token.text) || lookup(j->members, j->l.token.text) ||
      lookup(j->declared_types, j->l.token.text) || token_is(&j->l, "this") ||
      token_is(&j->l, "super") || token_is(&j->l, "System")) {
    return;
  }
  Lexer look = j->l;
  const char *qualified = look.token.text;
  lex_next(&look);
  while (token_take(&look, ".") && look.token.kind == TOK_NAME) {
    const char *simple = look.token.text;
    qualified = format(j, "%s.%s", qualified, simple);
    if (strlen(qualified) > 512) {
      error(j, "qualified name too long");
    }
    const char *name = declare_qualified(j, qualified, simple);
    if (name) {
      while (j->l.token.start < look.token.start) {
        next(j);
      }
      j->l.token.text = name;
      return;
    }
    lex_next(&look);
  }
}

static void package_imports(Java *j) {
  for (Name *name = j->qualified; name; name = name->next) {
    emit_import(j, name->name, name->type, 1);
  }
  for (Reference *r = j->references; r; r = r->next) {
    const char *simple = r->token.text, *name = simple;
    if (lookup(j->declared_types, simple) || lookup(j->qualified, simple)) {
      continue;
    }
    if (j->package) {
      size_t n = strlen(j->package) + strlen(simple) + 2;
      char *qualified = source_alloc(j->l.source->arena, n);
      snprintf(qualified, n, "%s.%s", j->package, simple);
      name = qualified;
    }
    const char *file = source_import(j, name, r->token.start);
    if (!file) {
      for (Name *scope = j->imports; scope; scope = scope->next) {
        const char *candidate =
            source_import(j, format(j, "%s.%s", scope->name, simple), r->token.start);
        if (candidate) {
          if (file && strcmp(file, candidate)) {
            source_error(j->l.source, r->token.start, "Java: ambiguous import %s",
                         simple);
          }
          file = candidate;
        }
      }
    }
    file = file ? file : language_class(j, simple);
    if (file) {
      j->l.token.start = r->token.start;
      for (Name *s = j->spelled->classes; s; s = s->next) {
        r->runtime |= s->used & 2 && s->type && !strcmp(s->type, simple);
      }
      emit_import(j, simple, file, r->runtime);
    }
  }
}

/* Both SDK modules and a source directory may explicitly bind an imported
 * Java name to an entry. A local table can name a separately built ZX
 * library. Ambiguity with another binding or a source unit is an error. */
static const char *binding_table(Java *j, const char *path, const char *name, size_t at,
                                 const char *target) {
  FILE *file = host_fopen(path, "rb");
  if (!file) {
    if (errno != ENOENT && errno != ENOTDIR) {
      zx_error("cannot open Java binding table %s", path);
    }
    return target;
  }
  if (!strncmp(name, "java.", 5) && !library_class(j, name) &&
      readable(
          format(j, "%.*sjava.types", (int)(strrchr(path, '/') + 1 - path), path))) {
    fclose(file); /* This source does not use that library. */
    return target;
  }
  int matched = 0;
  char qualified[512], entry[256];
  while (fscanf(file, "%511s %255s", qualified, entry) == 2) {
    /* A binding may expose different slots for a field and a method, or
     * for Java overloads whose parameter types share a runtime value. */
    char *member = strchr(qualified, '#');
    if (member) {
      *member++ = 0;
      size_t prefix = strlen(name);
      if (!matched || strncmp(name, qualified, prefix) ||
          (qualified[prefix] && qualified[prefix] != '.')) {
        continue;
      }
      char *result = strchr(entry, ':');
      if (!result && strchr(entry, '.')) {
        continue; /* members.h reads what a member needs. */
      }
      if (!result || result == entry || !result[1] || !*member) {
        fclose(file);
        source_error(j->l.source, at, "Java: malformed member binding for %s", name);
      }
      *result++ = 0;
      const char *simple = strrchr(qualified, '.');
      simple = format(j, "%s", simple ? simple + 1 : qualified);
      Name *owner = lookup(j->bound_types, simple);
      if (!owner) {
        declare(j, &j->bound_types, simple, format(j, "%s", qualified), 0);
        owner = j->bound_types;
      }
      char *signature = strchr(member, '(');
      if (signature) {
        *signature++ = 0;
        size_t length = strlen(signature);
        if (!length || signature[length - 1] != ')') {
          fclose(file);
          source_error(j->l.source, at, "Java: invalid binding signature for %s", name);
        }
        signature[length - 1] = 0;
      }
      declare(j, &owner->members, format(j, "%s", member), format(j, "%s", result), 0);
      owner->members->overload = format(j, "%s", entry);
      owner->members->signature = signature ? format(j, "%s", signature) : NULL;
      continue;
    }
    if (strcmp(name, qualified)) {
      continue;
    }
    if (target) {
      fclose(file);
      source_error(j->l.source, at, "Java: ambiguous import %s", name);
    }
    matched = 1;
    size_t n = (size_t)(strrchr(path, '/') + 1 - path);
    const char *directory = source_text(j->l.source->arena, path, n);
    target = format(j, "%s%s", directory, entry);
    load_library(j, directory);
  }
  int failed = ferror(file);
  if (fclose(file) || failed) {
    zx_error("cannot read Java binding table %s", path);
  }
  return target;
}

static const char *callback_record(Java *j, char tag, const char *name) {
  return sdk_metadata(j->l.source->arena, j->frontend->compiler_root, tag, name);
}

static const char *next_field(const char *field) {
  return field + strlen(field) + 1;
}

static void enable_network_values(Java *j);

/* A callback may refer to itself or to another callback in its contract.
 * Declare each reachable type once. Only explicit imports expose a simple
 * name, so transitive dependencies never shadow an application type. */
static void android_listener(Java *j, const char *name, const char *members,
                             const char *simple) {
  const char *symbol = next_field(members);
  const char *kind = next_field(symbol);
  if (*symbol) {
    if (lookup(j->android_emitted, symbol)) {
      return;
    }
    declare(j, &j->android_emitted, symbol, NULL, 0);
  }
  /* An imported interface may reference other listeners even if no
   * callback refers back to it. Emit its dependencies in either case. */
  for (const char *dependency = next_field(kind); *dependency;
       dependency = next_field(dependency)) {
    android_listener(j, dependency, callback_record(j, 'C', dependency), NULL);
  }
  /* Callback signatures can refer to executable library types that the
   * caller never imports directly. */
  if (strstr(members, "$Matcher")) {
    j->scan = 1;
  }
  if (strstr(members, "$UnixFile")) {
    enable_network_values(j);
  }
  if (strstr(members, "$Calendar")) {
    j->calendar |= JAVA_EPOCH_INSTANT;
  }
  if (strstr(members, "$GraphicsPointF")) {
    graphics_type(j, GRAPH_POINT_F);
  }
  if (strstr(members, "$GraphicsRectF")) {
    graphics_type(j, GRAPH_RECT_F);
  }
  if (strstr(members, "$GraphicsPoint")) {
    graphics_type(j, GRAPH_POINT);
  }
  if (strstr(members, "$GraphicsRect") || strstr(members, "$GraphicsInsets")) {
    graphics_type(j, GRAPH_RECT);
  }
  if (strstr(members, "$JavaCharSequence")) {
    j->char_sequences = 1;
  }
  /* The inherited marker also identifies application-defined finders. */
  if (!strcmp(name, segment_finder)) {
    write_word(j, format(j, "abstract class %s { '[[java:%s]]'=true; %s }", simple,
                         segment_finder, members));
    return;
  }
  write_word(
      j, format(j, *kind == '1' ? "abstract class %s { %s }" : "interface %s { %s }",
                *symbol ? symbol : simple, members));
}

/* Keep SDK types separate from built-ins used by generated helpers. */
static const char *android_type_alias(Java *j, const char *simple) {
  if (!strcmp(simple, "Map") || !strcmp(simple, "Set") || !strcmp(simple, "Array") ||
      !strcmp(simple, "Date")) {
    const char *alias = format(j, "$javaImported%s", simple);
    declare(j, &j->import_aliases, simple, alias, 0);
    return alias;
  }
  return simple;
}

/* Whether METHOD replaces one of java.lang.Object, which every caller knows. */
static int object_method(const Name *method) {
  return !method->is_static &&
         ((!method->arity &&
           (!strcmp(method->name, "toString") || !strcmp(method->name, "hashCode"))) ||
          (method->arity == 1 && !strcmp(method->name, "equals") &&
           !strcmp(method->arguments->type, "Object")));
}

/* The name of an overload, by its number of arguments or by their types. */
static const char *overload_name(Java *j, Name *method) {
  if (object_method(method)) {
    return method->name;
  }
  if (method->by_arity) {
    return method->arity < 0 ? format(j, "%s$$variadic", method->name)
                             : format(j, "%s$$arity%d", method->name, method->arity);
  }
  size_t size = strlen(method->name) + 3 * strlen(method->signature) + 4;
  char *name = source_alloc(j->l.source->arena, size);
  char *dest = name + snprintf(name, size, "%s$$", method->name);
  for (const char *p = method->signature; *p; ++p) {
    if (*p == '[' && p[1] == ']') {
      memcpy(dest, "$array", 6);
      dest += 6;
      ++p;
    } else if (*p == ',') {
      *dest++ = '$';
      *dest++ = '$';
    } else {
      *dest++ = *p == '.' ? '$' : *p;
    }
  }
  *dest = 0;
  return name;
}

static void binding(Java *j, const char *name, const char *simple, size_t at,
                    Name **members) {
  const char *directory = format(j, "%s/modules", j->frontend->compiler_root);
  const char *target = source_import(j, name, at);
  const char *source = j->l.source->path, *slash = strrchr(source, '/');
  const char *local =
      slash ? format(j, "%s/java.bindings",
                     source_text(j->l.source->arena, source, slash - source))
            : NULL;
  if (local) {
    target = binding_table(j, local, name, at, target);
  }
  const char *kind = target ? strrchr(target, '.') : NULL;
  if (kind && strcmp(kind, ".java")) {
    declare(j, &j->outside_types, simple, NULL, 0);
  }
  char **names = NULL;
  int count = host_list(directory, &names);
  if (count < 0) {
    zx_error("cannot list Java binding modules %s: %s", directory, strerror(errno));
  }
  for (int i = 0; i < count; i++) {
    if (names[i][0] != '.') {
      const char *table = format(j, "%s/%s/java.bindings", directory, names[i]);
      if (!local || strcmp(table, local)) {
        target = binding_table(j, table, name, at, target);
      }
    }
    free(names[i]);
  }
  free(names);
  if (!target && library_class(j, name)) {
    return; /* The library has no entry for it, but a program may name it. */
  }
  if (!target) {
    if (sdk_class(j, name)) {
      if (!strcmp(name, "javax.swing.plaf.synth.SynthPainter") && !*members) {
        synth_painter_slots(j, members);
      }
      /* Only SDK imports and qualified uses get contracts. A source binding above
       * takes precedence, and repeated imports must not redeclare a type. */
      int shared = java_profile() != JAVA_JDK &&
                   (!strncmp(name, "javax.", 6) || !strncmp(name, "org.", 4) ||
                    !strncmp(name, "java.", 5));
      if ((shared || !strncmp(name, "android.", 8)) &&
          !lookup(j->declared_types, simple)) {
        const char *contract = callback_record(j, 'C', name);
        if (contract) {
          const char *alias = android_type_alias(j, simple);
          declare(j, &j->android_types, alias, name, 0);
          android_listener(j, name, contract, alias);
          /* Only the requested spelling participates in Java lookup.
           * A reachable contract can also have been emitted transitively. */
          const char *symbol = next_field(contract);
          const char *field = next_field(next_field(symbol));
          while (*field) {
            field = next_field(field);
          }
          /* Each overload has a name, result type, arity and parameter signature. */
          for (field = next_field(field); *field;) {
            const char *result = next_field(field);
            const char *arity = next_field(result);
            const char *parameter = next_field(arity);
            declare(j, members, field, result, 0);
            field = next_field(parameter);
            Name *m = *members;
            m->arity = atoi(arity);
            m->by_arity = !*parameter;
            m->signature = m->by_arity ? NULL : parameter;
            m->overload = overload_name(j, m);
          }
          if (*symbol) {
            declare(j, &j->android_listeners, alias, symbol, 0);
            write_word(j, format(j, "type %s = %s;", alias, symbol));
          }
          /* Raw Java actions in Android callbacks accept user classes as
           * well as lambda objects. Record only direct SDK references. */
          if (!strcmp(name, "java.lang.Runnable") ||
              !strcmp(name, "java.util.concurrent.Callable") ||
              !strcmp(name, "java.util.function.Consumer") ||
              !strcmp(name, "java.util.function.IntFunction")) {
            declare(j, &j->android_actions, name, simple, 0);
          }
          return;
        }
        /* A framework object passed to an app callback is opaque. Keep its
         * identity distinct from other imported SDK types even when null. */
        const char *storage = callback_record(j, 'R', name);
        if (storage) {
          if (!strcmp(name, "java.util.regex.Matcher")) {
            j->scan = 1;
          }
          int graphics = graphics_kind(j, name);
          if (graphics) {
            graphics_type(j, graphics);
          }
          simple = android_type_alias(j, simple);
          declare(j, &j->android_types, simple, name, 0);
          write_word(j, format(j, "type %s = %s;", simple, storage));
        }
      }
      return;
    }
    source_error(j->l.source, at, "Java: unsupported import %s", name);
  }
  /* Keep imported classes distinct from the Array and Map intrinsics in
   * generated helpers. Only type references use these aliases, so fields
   * and local variables retain their Java names. */
  if (!strcmp(simple, "Array") || !strcmp(simple, "Map")) {
    const char *alias = format(j, "$javaImported%s", simple);
    declare(j, &j->import_aliases, simple, alias, 0);
    simple = format(j, "%s as %s", simple, alias);
  }
  /* A class can also be the source of static imports. */
  Name *written = lookup(j->bound_imports, simple);
  if (!written || strcmp(written->type, target)) {
    declare(j, &j->bound_imports, simple, target, 0);
    emit_import(j, simple, target, 1);
  }
}

/* Bind SDK contracts before the declaration scan and the body pass. Do not
 * expose an unimported simple name or replace a source unit with an SDK type. */
static void qualified_imports(Java *j) {
  if (java_profile() == JAVA_JDK) {
    return;
  }
  for (int i = SPAN_MUTABLE; i <= SPAN_SELECTION; i++) {
    const char *simple = strrchr(span_owners[i], '.') + 1;
    if (uses_text_wildcard(j, simple)) {
      declare(j, &j->declared_types, simple, span_owners[i], 0);
    }
  }
  if (uses_text_wildcard(j, "TextUtils")) {
    declare(j, &j->declared_types, "TextUtils", text_utils_owner, 0);
    text_nested_types(j, &j->declared_types->nested);
  }
  if (uses_text_wildcard(j, "SegmentFinder")) {
    Name *members = NULL;
    binding(j, segment_finder, "SegmentFinder", j->l.token.start, &members);
    declare(j, &j->declared_types, "SegmentFinder", segment_finder, 0);
    j->declared_types->members = members;
    segment_nested_type(j, &j->declared_types->nested);
  }
  /* Unicode translation has already run. No qualified SDK name can
   * begin without one of the spellings accepted by sdk_package. */
  const char *text = j->l.source->text + j->l.token.start;
  if (!strstr(text, "android") && !strstr(text, "java") && !strstr(text, "org") &&
      !strchr(text, '\\')) {
    return;
  }
  Lexer scan = j->l;
  while (scan.token.kind != TOK_END) {
    if (!sdk_package(&scan)) {
      lex_next(&scan);
      continue;
    }
    const char *name = scan.token.text;
    size_t at = scan.token.start;
    lex_next(&scan);
    while (token_take(&scan, ".") && scan.token.kind == TOK_NAME) {
      name = format(j, "%s.%s", name, scan.token.text);
      lex_next(&scan);
      if (strlen(name) > 512) {
        break;
      }
      if (lookup(j->android_qualified, name) || !sdk_public_type(j, name)) {
        continue;
      }
      int contract = prescribed_type(name) || splitter_type(name) || span_kind(name);
      contract =
          contract || callback_record(j, 'C', name) || callback_record(j, 'R', name);
      if (!contract || source_import(j, name, at)) {
        continue;
      }
      const char *alias = format(j, "$qualified%u", ++j->serial);
      Name *members = NULL;
      binding(j, name, alias, at, &members);
      declare(j, &j->declared_types, alias, name, 0);
      j->declared_types->members = members;
      declare(j, &j->android_qualified, name, alias, 0);
    }
  }
}

/* The classes of java.util that are no collections, for import java.util.*. */
static void util_names(Java *j) {
  static const char *const names[] = {"Arrays", "Comparator", "Locale", "Objects"};
  for (size_t i = 0; i < sizeof names / sizeof *names; i++) {
    if (!lookup(j->declared_types, names[i])) {
      declare(j, &j->declared_types, names[i], format(j, "java.util.%s", names[i]), 0);
    }
  }
}

static int declares_class(Java *j, const char *simple);
static int function_name(const char *type);
typedef struct ThrowableType ThrowableType;
static const ThrowableType *throwable_type(const char *name);
typedef struct IoErrorType IoErrorType;
static const IoErrorType *io_error_type(const char *name);

/* The functional interfaces and the exceptions of a PACKAGE that this source names. */
static void package_names(Java *j, const char *package) {
  int selector = 0;
  for (Lexer scan = j->l; scan.token.kind != TOK_END; lex_next(&scan)) {
    const char *simple = scan.token.text;
    size_t at = scan.token.start;
    int named = scan.token.kind == TOK_NAME && !selector;
    selector = token_is(&scan, ".");
    const char *name = named ? format(j, "%s.%s", package, simple) : "";
    if ((!function_name(name) && !throwable_type(name) && !io_error_type(name)) ||
        lookup(j->declared_types, simple) || declares_class(j, simple) ||
        source_import(j, j->package ? format(j, "%s.%s", j->package, simple) : simple,
                      at)) {
      continue;
    }
    Name *members = NULL;
    binding(j, name, simple, at, &members);
    declare(j, &j->declared_types, simple, name, 0);
    j->declared_types->members = members;
  }
}

static void path(Java *j, int imported) {
  int is_static = imported && take(j, "static");
  size_t at = j->l.token.start;
  const char *simple = identifier(j);
  char *name = source_text(j->l.source->arena, simple, strlen(simple));
  while (take(j, ".")) {
    if (imported && !is_static && take(j, "*")) {
      declare(j, &j->imports, name, NULL, 0);
      if (!strcmp(name, "java.util")) {
        util_names(j);
      }
      package_names(j, name);
      goal_imports(j, &j->declared_types, name);
      exercise_imports(j, &j->declared_types, name);
      health_sample_imports(j, &j->declared_types, name);
      speech_imports(j, &j->declared_types, name);
      if (java_profile() != JAVA_JDK &&
          (!strcmp(name, print_attributes) || !strcmp(name, print_document) ||
           !strcmp(name, "android.print"))) {
        print_nested_types(j, &j->declared_types, name);
      } else if (java_profile() != JAVA_JDK && !strcmp(name, segment_finder)) {
        segment_nested_type(j, &j->declared_types);
      } else if (java_profile() != JAVA_JDK && !strcmp(name, text_utils_owner)) {
        text_nested_types(j, &j->declared_types);
      }
      expect(j, ";");
      return;
    }
    if (is_static && (token_is(&j->l, "*") || after(j, ";"))) {
      if (take(j, "*")) {
        const char *file = source_import(j, name, at);
        if (!file && sdk_class(j, name)) {
          android_imports(j, name, simple);
          const char *prefix = format(j, "%s#", name);
          size_t length = strlen(prefix);
          const char *table =
              sdk_tables(j->l.source->arena, j->frontend->compiler_root);
          for (size_t index = sdk_lower_bound(table, prefix);
               index < sdk_count(table) &&
               !strncmp(sdk_name(table, index), prefix, length);
               index++) {
            declare(j, &j->static_imports, sdk_name(table, index) + length, simple, 1);
          }
          break;
        }
        Name *library = file ? NULL : library_class(j, name);
        if (library) {
          for (Name *m = members_of(j, library); m; m = m->next) {
            if (m->is_static && strcmp(m->name, "new")) {
              declare(j, &j->static_imports, m->name, simple, 1);
            }
          }
          break;
        }
        if (!file) {
          error(j, "static wildcard import requires a source class");
        }
        Source unit = {.path = file, .arena = j->l.source->arena};
        unit.text = frontend_read_source(j->frontend, file, &unit.length);
        Lexer l = {.source = &unit, .rules = &java_lexer_rules};
        int depth = 0;
        lex_next(&l);
        while (l.token.kind != TOK_END) {
          if (token_is(&l, "{")) {
            depth++;
          }
          if (token_is(&l, "}")) {
            depth--;
          }
          if (depth == 1 && token_take(&l, "static")) {
            while (token_take(&l, "public") || token_take(&l, "final")) {
            }
            if (l.token.kind == TOK_NAME) {
              lex_next(&l);
              if (l.token.kind == TOK_NAME) {
                declare(j, &j->static_imports, l.token.text, simple, 1);
              }
            }
            continue;
          }
          lex_next(&l);
        }
      } else {
        declare(j, &j->static_imports, identifier(j), simple, 1);
      }
      break;
    }
    simple = identifier(j);
    size_t n = strlen(name) + strlen(simple) + 2;
    if (n > 512) {
      error(j, "qualified name too long");
    }
    char *joined = source_alloc(j->l.source->arena, n);
    snprintf(joined, n, "%s.%s", name, simple);
    name = joined;
  }
  if (imported) {
    if (!strchr(name, '.')) {
      source_error(j->l.source, at, "Java: expected a qualified import");
    }
    if (!is_static && (!strcmp(name, "java.util.ServiceLoader") ||
                       !strcmp(name, "java.lang.CharSequence"))) {
      expect(j, ";");
      return;
    }
    if (!is_static) {
      name = (char *)shipped_class(j, name);
    }
    if (!is_static && nested_import(j, name, simple, at)) {
      expect(j, ";");
      return;
    }
    Name *prior = lookup(j->declared_types, simple);
    Name *members =
        prior && prior->type && !strcmp(prior->type, name) ? prior->members : NULL;
    binding(j, name, simple, at, &members);
    declare(j, &j->declared_types, simple, name, 0);
    j->declared_types->members = members;
    Name *library = lookup(j->libraries->classes, name);
    if (library) {
      import_library(j, library, simple);
    }
    health_sample_imports(j, &j->declared_types->nested, name);
    if (!strcmp(name, tts_owner)) {
      speech_imports(j, &j->declared_types->nested, name);
    } else if (exercise_kind(name) ||
               !strcmp(name, "android.health.connect.datatypes.ExerciseRoute")) {
      exercise_imports(j, &j->declared_types->nested, name);
    } else if (goal_base(name) >= 0) {
      goal_imports(j, &j->declared_types->nested, name);
    } else if (java_profile() != JAVA_JDK &&
               (!strcmp(name, print_attributes) || !strcmp(name, print_document))) {
      print_nested_types(j, &j->declared_types->nested, name);
    } else if (java_profile() != JAVA_JDK && !strcmp(name, segment_finder)) {
      segment_nested_type(j, &j->declared_types->nested);
    } else if (java_profile() != JAVA_JDK && !strcmp(name, text_utils_owner)) {
      text_nested_types(j, &j->declared_types->nested);
    }
  } else {
    j->package = name;
    if (shipped_package(format(j, "%s.", name))) {
      package_names(j, name);
    }
  }
  expect(j, ";");
}

static int integral(const char *name);

/* A declared interface keeps its Java type during parsing. The generated
 * annotation describes the supported element storage of the implementation. */
static const char *collection_type(const char *owner) {
  static const struct {
    const char *name, *storage;
  } types[] = {{"java.util.Collection", "$Sequence"},
               {"java.util.List", "$Sequence"},
               {"java.util.ArrayList", "$Sequence"},
               {"java.util.AbstractList", "$Sequence"},
               {"java.util.AbstractSequentialList", "$Sequence"},
               {"java.util.AbstractCollection", "$Sequence"},
               {"java.util.SequencedCollection", "$Sequence"},
               {"java.util.Queue", "$Sequence"},
               {"java.util.Deque", "$Sequence"},
               {"java.util.AbstractQueue", "$Sequence"},
               {"java.util.concurrent.BlockingQueue", "$Sequence"},
               {"java.util.concurrent.BlockingDeque", "$Sequence"},
               {"java.util.concurrent.TransferQueue", "$Sequence"},
               {"java.util.Dictionary", "$StringMap"},
               {"java.util.AbstractMap", "$StringMap"},
               {"java.util.Map", "$StringMap"},
               {"java.util.Map.Entry", "$Pair"},
               {"java.util.SortedMap", "$StringMap"},
               {"java.util.NavigableMap", "$StringMap"},
               {"java.util.SequencedMap", "$StringMap"},
               {"java.util.concurrent.ConcurrentHashMap", "$StringMap"},
               {"java.util.concurrent.ConcurrentMap", "$StringMap"},
               {"java.util.concurrent.ConcurrentNavigableMap", "$StringMap"},
               {"java.util.HashSet", "$StringSet"},
               {"java.util.LinkedHashSet", "$StringSet"},
               {"java.util.TreeSet", "$StringSet"},
               {"java.util.concurrent.ConcurrentSkipListSet", "$StringSet"},
               {"java.util.concurrent.CopyOnWriteArraySet", "$StringSet"},
               {"java.util.concurrent.ConcurrentHashMap.KeySetView", "$StringSet"},
               {"java.util.Set", "$StringSet"},
               {"java.util.AbstractSet", "$StringSet"},
               {"java.util.SortedSet", "$StringSet"},
               {"java.util.NavigableSet", "$StringSet"},
               {"java.util.SequencedSet", "$StringSet"},
               {NULL, NULL}};

  if (strncmp(owner, "java.util.", 10)) {
    return NULL;
  }
  const size_t n = strcspn(owner, "<");
  for (int i = 0; types[i].name; i++) {
    if (strlen(types[i].name) == n && !strncmp(owner, types[i].name, n)) {
      if (!strcmp(types[i].storage, "$Sequence") &&
          !strcmp(owner + n, "<$Rfc822Token>")) {
        return types[i].storage;
      }
      const char *args = (!strcmp(types[i].storage, "$StringMap") ||
                          !strcmp(types[i].storage, "$Pair"))
                             ? "<string,string>"
                             : "<string>";
      return !owner[n] || !strcmp(owner + n, args) ? types[i].storage : NULL;
    }
  }
  return NULL;
}

static const char *swing_text_type(const char *owner);
static const char *awt_type(const char *owner);
static int ui_delegate_type(Java *j, const char *owner);
static int swing_type(Java *j, const char *owner);
static const char *swing_storage(Java *j, const char *owner);
static int print_set_type(const char *owner);
static const char *print_value_type(const char *owner);

#include "sql_errors.h"
#include "util_errors.h"
#include "io_errors.h"
#include "diagnostics.h"
#include "rows.h"
#include "logging.h"
static const char *net_type(Java *j, const char *owner);
static const char *management_type(const char *owner);
static void enable_management(Java *j);
#include "xml_stax.h"
#include "text_format.h"
#include "scanner.h"
#include "locales.h"
#include "serial.h"
#include "image_params.h"
#include "image_streams.h"
#include "midi.h"
#include "naming.h"
#include "xml_sax.h"
#include "xml_dom.h"
#include "dom_css.h"
#include "dom_html.h"
#include "xml_transform.h"
#include "xml_bindings.h"
static int future_type(const char *name);
#include "synchronizers.h"
#include "functions.h"
#include "awt_multicast.h"
#include "source_nodes.h"
#include "source_visitors.h"
#include "source_scanners.h"
#include "swing_multi.h"
#include "trees.h"
#include "streams.h"
#include "data_buffers.h"
#include "samples.h"
#include "rasters.h"
#include "images.h"

static int builder_type(Java *j, const char *name) {
  if (!strncmp(name, "java.lang.", 10)) {
    name += 10;
  } else if (lookup(j->declared_types, name)) {
    return 0;
  }
  return !strcmp(name, "StringBuilder") || !strcmp(name, "StringBuffer");
}

static const char *imported_type(Java *j, const char *name) {
  Name *alias = lookup(j->import_aliases, name);
  if (alias) {
    return alias->type;
  }
  Name *declared = lookup(j->declared_types, name);
  if (declared && declared->type &&
      !strcmp(declared->type, "javax.swing.plaf.synth.ColorType")) {
    j->swing = j->synth = 1;
    return "$SynthColorType";
  }
  const char *owner = declared ? declared->type : name;
  if (owner && !strcmp(owner, "org.w3c.dom.css.CSS2Properties")) {
    j->dom_css = 1;
    return "$CSS2Properties";
  }
  const char *html = dom_html_type(j, owner);
  if (html) {
    return html;
  }
  const char *visitor = source_visitor_type(j, owner);
  if (visitor) {
    return visitor;
  }
  if (declared && declared->type && function_type(declared->type) &&
      (!lookup(j->android_types, name) || lookup(j->android_actions, declared->type))) {
    return declared->type;
  }
  if (!declared && !strcmp(name, "Runnable")) {
    return "java.lang.Runnable";
  }
  return name;
}

/* Values of any kind can be Comparable, strings and numbers among them. */
static int comparable_kind(Java *j, const char *kind) {
  size_t n = strcspn(kind, "<");
  return ((n == 10 && !strncmp(kind, "Comparable", n)) ||
          (n == 20 && !strncmp(kind, "java.lang.Comparable", n))) &&
         !lookup(j->declared_types, "Comparable");
}

static const char *mapped_type(Java *j, const char *base);

/* A class of a source where the generated text names it. */
static const char *written_type(Java *j, const char *kind) {
  return strchr(kind, '<') && class_of(j, kind) ? mapped_type(j, kind) : kind;
}

static const char *library_value(Java *j, Name *class);

/* The same for a class that the program creates or extends. */
static const char *written_class_value(Java *j, const char *kind) {
  Name *class = class_of(j, kind);
  if (class && class->home && !strncmp(kind, "$$", 2)) {
    library_value(j, class);
  }
  return written_type(j, kind);
}

/* The classes of java.time whose values are one kind of object in the output. */
static int calendar_type(const char *owner) {
  static const char *const names[] = {"Instant",       "LocalDate",
                                      "LocalTime",     "LocalDateTime",
                                      "ZonedDateTime", "OffsetDateTime"};
  for (size_t i = 0;
       !strncmp(owner, "java.time.", 10) && i < sizeof names / sizeof *names; i++) {
    if (!strcmp(owner + 10, names[i])) {
      return 1;
    }
  }
  return 0;
}

/* The other classes of java.time but those that format. */
static int time_type(const char *owner) {
  return !strncmp(owner, "java.time.", 10) && strncmp(owner + 10, "format.", 7) &&
         !strstr(owner, "Exception");
}

static const char *mapped_type(Java *j, const char *base) {
  Name *class = class_of(j, base);
  if (class && (class->prefix || (class->home && strchr(base, '$')))) {
    return library_storage(j, class, base);
  }
  if (class && class->home) {
    name_in_type(j, class);
  }
  if (class && strchr(base, '<')) {
    const char *name = source_text(j->l.source->arena, base, strcspn(base, "<"));
    return typed_arguments(j, imported_type(j, name), base);
  }
  if (class && !class->prefix && class->parameters) {
    return raw_arguments(j, class, imported_type(j, base));
  }
  if (throwable_named(j, base)) {
    /* An error can have several forms, which the helpers tell apart. */
    return "any";
  }
  base = imported_type(j, base);
  if (j->source_visitors && source_node_type(base)) {
    return format(j, "(%s|null)", base);
  }
  const SparseArrayType *sparse = sparse_array(j, base);
  if (sparse) {
    return sparse_storage(j, sparse, base);
  }
  if (half_owner(j, base)) {
    return half_type(j);
  }
  if (rs_packer(j, base)) {
    return rs_packer_type(j);
  }
  int matrix = rs_matrix(j, base);
  if (matrix) {
    return rs_matrix_type(j, matrix);
  }
  Name *vector = rs_vector(j, base);
  if (vector) {
    return vector->base;
  }
  int mail = rfc822_kind(j, base);
  if (mail) {
    return rfc822_type(j, mail);
  }
  int graphics = graphics_kind(j, base);
  if (graphics) {
    return graphics_type(j, graphics);
  }
  const StyleSpan *style = style_span(j, base);
  if (style) {
    return style_type(j, style);
  }
  const HealthUnit *unit = health_unit(j, base);
  if (unit) {
    return health_unit_type(j, unit);
  }
  Name *bean_import = lookup(j->declared_types, base);
  const char *imported_owner = bean_import ? bean_import->type : base;
  if (imported_owner && !strcmp(imported_owner, "java.nio.ByteOrder")) {
    return "any"; /* Its name. */
  }
  if (imported_owner && !strcmp(imported_owner, "javax.accessibility.Accessible")) {
    j->swing = 1;
    return "$JavaAccessible";
  }
  const char *synth = synth_type(imported_owner);
  if (synth) {
    j->swing = j->synth = 1;
    return synth;
  }
  if (imported_owner && !strcmp(imported_owner, "javax.swing.plaf.synth.Region")) {
    sdk_descriptor(j, "javax.swing.plaf.synth.Region.PANEL");
    return "$jdkRegion";
  }
  if (imported_owner && ui_delegate_type(j, imported_owner)) {
    j->swing = 1;
    const char *role = specialized_ui(imported_owner);
    if (role) {
      j->multi_ui = 1;
      return format(j, "$%s", role);
    }
    const char *storage = swing_storage(j, imported_owner);
    if (!strcmp(storage, "$MultiUIDelegate")) {
      j->multi_ui = 1;
    }
    return storage;
  }
  if (imported_owner && !strcmp(imported_owner, "java.awt.font.TextHitInfo")) {
    j->text_hits = 1;
    return "$TextHit";
  }
  const char *adapter = awt_adapter_type(imported_owner);
  if (adapter) {
    j->awt_adapters = 1;
    return adapter;
  }
  const char *callback = awt_callback_type(imported_owner);
  if (callback) {
    j->awt_multicast = j->events = 1;
    return callback;
  }
  if (imported_owner && !strcmp(imported_owner, "java.awt.AWTEventMulticaster")) {
    j->awt_multicast = 1;
    return "$AwtMulticaster";
  }
  if (imported_owner && (!strcmp(imported_owner, "java.util.EventListener") ||
                         !strcmp(imported_owner, "java.lang.Void") ||
                         (!class && !strcmp(imported_owner, "Void")))) {
    return "any";
  }
  /* Use the concrete java.time value for Android locals, including when the
   * SDK callback index also contains an opaque Duration declaration. */
  if (imported_owner && !strcmp(imported_owner, "java.time.Duration")) {
    j->calendar |= 1;
    j->amounts = 1;
    return java_profile() == JAVA_JDK ? "any" : "($Duration|null)";
  }
  if (imported_owner && calendar_type(imported_owner)) {
    j->calendar |= JAVA_EPOCH_INSTANT;
    return java_profile() == JAVA_JDK ? "any" : "($Calendar|null)";
  }
  if (imported_owner && time_type(imported_owner)) {
    j->calendar |= 1;
    return "any";
  }
  if (imported_owner && !strcmp(imported_owner, "java.util.BitSet")) {
    j->bits = j->pipelines = 1;
    return "any";
  }
  const HealthSample *sample = health_sample(imported_owner);
  if (sample) {
    return health_sample_type(j, sample);
  }
  int exercise = exercise_kind(imported_owner);
  if (exercise) {
    return exercise_type(j, exercise);
  }
  int speech = speech_kind(imported_owner);
  if (speech) {
    return speech_type(j, speech);
  }
  const ExerciseGoal *goal = exercise_goal(imported_owner);
  if (goal) {
    return goal_type(j, goal);
  }
  if (goal_base(imported_owner) >= 0) {
    return goal_base_type(j, goal_base(imported_owner));
  }
  /* In the Android SDK MatchResult is an interface with overload slots.
   * User implementations need only the contract, not Matcher state. */
  if (bean_import && bean_import->type &&
      !strcmp(bean_import->type, "java.util.regex.MatchResult") &&
      lookup(j->android_types, base)) {
    return base;
  }
  if (sdk_string_iterator(j, base)) {
    return "{hasNext():boolean;next():string;remove():void}";
  }
  int span = span_kind(bean_import ? bean_import->type : base);
  if (span == SPAN_MUTABLE || span == SPAN_IMMUTABLE) {
    return span_type(j, span);
  }
  if (splitter_type(bean_import ? bean_import->type : base)) {
    return enable_splitter(j);
  }
  if (prescribed_type(bean_import ? bean_import->type : base)) {
    return enable_segments(j);
  }
  int geometry = print_geometry(bean_import ? bean_import->type : base);
  if (geometry) {
    return print_geometry_type(j, geometry);
  }
  if (java_profile() != JAVA_JDK &&
      (icu_unit_type(base) || (bean_import && icu_unit_type(bean_import->type)))) {
    j->icu_unit_type = 1;
    return "$IcuUnit";
  }
  if (java_profile() != JAVA_JDK && (!strcmp(base, icu_version_owner) ||
                                     (bean_import && bean_import->type &&
                                      !strcmp(bean_import->type, icu_version_owner)))) {
    j->icu_versions = 1;
    return "$IcuVersion";
  }
  if (loose_type(base)
          ? !bean_import
          : bean_import && bean_import->type && loose_type(bean_import->type) &&
                !lookup(j->libraries->classes, bean_import->type)) {
    return "any";
  }
  if (bean_import && bean_import->type &&
      (bean_type(bean_import->type) || scan_type(bean_import->type) ||
       tree_type(bean_import->type) || image_type(bean_import->type) ||
       locale_type(bean_import->type) || text_format_type(bean_import->type) ||
       net_type(j, bean_import->type))) {
    base = bean_import->type;
  }
  if (diagnostic_arities(base) ||
      (bean_import && bean_import->type && diagnostic_arities(bean_import->type))) {
    j->diagnostics = j->throwables = 1;
    return "$Diagnostic";
  }
  if (io_error_type(base)) {
    j->io_errors = j->throwables = 1;
    return "$IoError";
  }
  if (util_error_arity(base) >= 0) {
    j->util_errors = j->throwables = 1;
    return "$UtilError";
  }
  if (sql_error_type(base)) {
    j->sql_errors = j->throwables = 1;
    return "$SQLException";
  }
  if (row_type(base)) {
    j->rows = 1;
    return row_type(base);
  }
  if (bean_type(base)) {
    j->events = 1;
    return bean_type(base);
  }
  if (!strcmp(base, "java.util.BitSet")) {
    j->bits = j->pipelines = 1;
    return "$JavaBits";
  }
  if (!strcmp(base, "java.util.HexFormat")) {
    j->hex_format = 1;
    return "$HexFormat";
  }
  if (logging_type(base)) {
    j->logging = 1;
    return logging_type(base);
  }
  if (xml_transform_type(base)) {
    j->streams |= STREAM_VIEWS | STREAM_OCTETS;
    j->xml_dom = j->xml_transform = 1;
    return xml_transform_type(base);
  }
  if (naming_type(base)) {
    j->naming = 1;
    return naming_type(base);
  }
  if (midi_type(base)) {
    j->midi = j->maps = j->sequences = 1;
    return midi_type(base);
  }
  if (image_stream_type(base)) {
    j->streams |= STREAM_VIEWS | STREAM_OCTETS;
    j->image_stream = j->buffers = 1;
    return image_stream_type(base);
  }
  if (image_param_type(base)) {
    j->image_param = 1;
    enable_images(j);
    return image_param_type(base);
  }
  if (serial_type(base)) {
    j->serial_rows = 1;
    return serial_type(base);
  }
  if (locale_type(base)) {
    j->locales = 1;
    return locale_type(base);
  }
  if (scan_type(base)) {
    j->scan = 1;
    return scan_type(base);
  }
  if (text_format_type(base)) {
    if (!strncmp(base, "java.time.", 10)) {
      enable_time_format(j);
    }
    j->text_format = 1;
    return text_format_type(base);
  }
  if (net_type(j, base)) {
    enable_network_values(j);
    return net_type(j, base);
  }
  if (management_type(base)) {
    enable_management(j);
    return management_type(base);
  }
  if (xml_stax_type(base)) {
    if (xml_stax_io_type(base)) {
      j->streams |= STREAM_VIEWS | STREAM_OCTETS;
      j->xml_stax_io = 1;
    }
    j->xml_stax = 1;
    return xml_stax_type(base);
  }
  if (xml_sax_type(base)) {
    j->xml_sax = j->throwables = 1;
    return xml_sax_type(base);
  }
  const char *xml = xml_library_type(j, base);
  if (xml) {
    return xml;
  }
  if (bean_import && imported_owner && xml_dom_type(imported_owner)) {
    /* SDK implementations satisfy the DOM interface without inheriting the
     * private state of the in-memory XML library's concrete nodes. */
    if (java_profile() == JAVA_ANDROID_JAR && lookup(j->android_types, base)) {
      return base;
    }
    base = imported_owner;
  }
  if (xml_dom_type(base)) {
    j->xml_dom = 1;
    return xml_dom_type(base);
  }
  if (future_type(base)) {
    j->threads = j->futures = 1;
    return "$Future";
  }
  if (sync_type(base)) {
    j->threads = j->synchronizers = 1;
    return sync_type(base);
  }
  if (function_type(base)) {
    j->functions |= 1;
    return "$JavaFn";
  }
  if (tree_type(base)) {
    j->trees = 1;
    return tree_type(base);
  }
  if (image_type(base)) {
    enable_images(j);
    return image_type(base);
  }
  if (raster_type(base)) {
    enable_rasters(j);
    return "$Raster";
  }
  if (sample_type(base)) {
    enable_samples(j);
    return "$Samples";
  }
  if (data_buffer_type(base) >= 0) {
    enable_data_buffers(j);
    return "$DataBuffer";
  }
  if (builder_type(j, base)) {
    j->builders = 1;
    return "$Builder";
  }
  if (j->source_visitors && source_node_list(base)) {
    j->sequences = 1;
    return "$Sequence";
  }
  if (j->source_visitors && !strcmp(base, "java.util.Set<$JdkEnum>")) {
    j->maps = 1;
    return "$StringSet";
  }
  const char *storage = collection_type(base);
  if (storage && strchr(base, '<')) {
    if (!strcmp(storage, "$Sequence")) {
      j->sequences = 1;
    } else {
      j->maps = 1;
    }
    return storage;
  }
  if (print_value_type(base)) {
    j->printing = 1;
    return print_value_type(base);
  }
  if (print_set_type(base)) {
    j->printing = 1;
    return "$PrintSet";
  }
  if (swing_text_type(base)) {
    j->swing_text = 1;
    return swing_text_type(base);
  }
  /* Callback annotations can name an imported desktop type by its simple
   * name. Resolve it just as we do for a fully qualified local. */
  if (bean_import && imported_owner &&
      (awt_type(imported_owner) || swing_type(j, imported_owner))) {
    base = imported_owner;
  }
  if (awt_type(base)) {
    j->awt = 1;
    j->geometry = 1;
    j->numeric |= 1;
    return awt_type(base);
  }
  if (swing_type(j, base)) {
    j->swing = 1;
    return swing_storage(j, base);
  }
  if ((!strcmp(base, "Exception") || !strcmp(base, "RuntimeException")) &&
      !lookup(j->declared_types, base)) {
    j->throwables = 1;
    /* The two classes share storage, but generic throws clauses must still
     * distinguish checked exceptions when substituting a lambda target. */
    return !strcmp(base, "Exception") ? "$JavaException" : "$JavaRuntimeException";
  }
  if (!strcmp(base, "long") && big_longs(j)) {
    return "any";
  }
  if (!strcmp(base, "double") || !strcmp(base, "float") || !strcmp(base, "long") ||
      integral(base)) {
    return "number";
  }
  if (!strcmp(base, "Object") && !lookup(j->declared_types, base)) {
    return "unknown";
  }
  if ((!strcmp(base, "Class") || !strncmp(base, "Class<", 6)) &&
      !lookup(j->declared_types, "Class")) {
    /* A Class parameter also needs its type when no class literal occurs. */
    class_object(j, "java.lang.Class");
    return "$JavaClass";
  }
  if (!strcmp(base, "String")) {
    return "string";
  }
  if (!strcmp(base, "CharSequence") && !lookup(j->declared_types, base)) {
    j->char_sequences = 1;
    return "$JavaCharSequence";
  }
  if (!strcmp(base, "Number") && !lookup(j->declared_types, base)) {
    return "any";
  }
  if (comparable_kind(j, base)) {
    return "any";
  }
  if (!strcmp(base, "Throwable") && !lookup(j->declared_types, base)) {
    return mapped_type(j, "Exception");
  }
  if (unboxed_kind(j, base)) {
    j->boxes |= 1;
    return format(j, "$%s", base);
  }
  Name *descriptor = lookup(j->declared_types, base);
  if (descriptor && descriptor->parameters) {
    const char *raw = base;
    for (Name *param = descriptor->parameters; param; param = param->next) {
      raw = format(j, "%s%cany", raw, raw == base ? '<' : ',');
    }
    return format(j, "%s>", raw);
  }
  return base;
}

/* Java treats adjacent closing angles as individual tokens in type lists.
 * Leave the shift operators intact everywhere else. */
static int split_type_close(Lexer *l) {
  if (!token_is(l, ">>") && !token_is(l, ">>>")) {
    return 0;
  }
  l->token.text++;
  l->token.start++;
  return 1;
}

static int skip_type_arguments(Lexer *look, unsigned depth) {
  if (!token_take(look, "<")) {
    return 1;
  }
  if (depth >= 160) {
    return 0;
  }
  do {
    if (token_take(look, "?") && !token_take(look, "extends") &&
        !token_take(look, "super")) {
      continue;
    }
    do {
      if (look->token.kind != TOK_NAME) {
        return 0;
      }
      lex_next(look);
    } while (token_take(look, "."));
    if (!skip_type_arguments(look, depth + 1)) {
      return 0;
    }
    while (token_take(look, "[")) {
      if (!token_take(look, "]")) {
        return 0;
      }
    }
  } while (token_take(look, ","));
  if (!split_type_close(look) && !token_take(look, ">")) {
    return 0;
  }
  Lexer inner = *look;
  if (token_take(&inner, ".") && inner.token.kind == TOK_NAME) {
    /* A class inside the one with these arguments. */
    lex_next(&inner);
    *look = inner;
    return skip_type_arguments(look, depth);
  }
  return 1;
}

/* Brackets after a variable name belong to its type: int a[]. */
static const char *bracketed(Java *j, const char *kind) {
  while (token_is(&j->l, "[") && after(j, "]")) {
    next(j);
    next(j);
    kind = format(j, "%s[]", kind);
  }
  return kind;
}

/* Move past one type name with its arguments and array brackets. */
static int skip_type(Lexer *look) {
  do {
    if (look->token.kind != TOK_NAME) {
      return 0;
    }
    lex_next(look);
  } while (token_take(look, "."));
  if (!skip_type_arguments(look, 0)) {
    return 0;
  }
  while (token_take(look, "[")) {
    if (!token_take(look, "]")) {
      return 0;
    }
  }
  return 1;
}

/* After the first bracket of an array creation: does another size or rank follow? */
static int sized_grid(Java *j) {
  Lexer look = j->l;
  for (int depth = 1; depth && look.token.kind != TOK_END; lex_next(&look)) {
    depth += token_is(&look, "[");
    depth -= token_is(&look, "]");
  }
  return token_is(&look, "[");
}

static const char grid_support[] =
    "function $grid(d:number[],at:number,v:any):any{const n=d[at];if(n<0)throw new "
    "Error('NegativeArraySizeException: '+n);const r:any[]=[];r.length=n;"
    "if(at+1===d.length)return r.fill(v);"
    "for(let i=0;i<n;i++)r[i]=$grid(d,at+1,v);return r;}";

/* A parenthesized type before an operand. A name in parentheses cannot be followed
 * by one of these tokens otherwise. */
static int reference_cast(Java *j) {
  Lexer look = j->l;
  return token_take(&look, "(") && skip_type(&look) && token_take(&look, ")") &&
         ((look.token.kind == TOK_NAME && !token_is(&look, "instanceof")) ||
          look.token.kind == TOK_STRING || look.token.kind == TOK_NUMBER ||
          token_is(&look, "(") || token_is(&look, "!") || token_is(&look, "~"));
}

/* The shared checker handles type arguments without runtime descriptors. */
static const Name *type_variable(Java *j, const char *name);
static const char *piece(Java *j, const char *text, size_t length);
static const char *own_kind(Java *j, const Name *class);
static const char *both_generics(Java *j, const char *first, const char *second);

/* Declares the type parameters of OUTER for a class inside it. GENERICS is the text of
 * the own ones, in front of them in the result. */
static const char *outer_parameters(Java *j, const Name *outer, const char *generics) {
  Name *own = j->type_parameters, **front = &j->type_parameters;
  const char *text = "";
  for (const Name *p = outer ? outer->parameters : NULL; p; p = p->next) {
    if (lookup(own, p->name)) {
      error(j, "type parameter of an enclosing class declared again");
    }
    declare(j, front, p->name, p->type, 0);
    front = &(*front)->next;
    const char *bound =
        p->type && !comparable_kind(j, p->type)
            ? format(j, "%s extends %s", p->name, mapped_type(j, p->type))
            : p->name;
    text = format(j, "%s%s%s", bound, *text ? ", " : "", text);
  }
  return *text ? both_generics(j, generics, format(j, "<%s>", text)) : generics;
}

/* KIND with the arguments that an inner class takes from the classes around it, where
 * their type parameters are in force. */
static const char *inner_kind(Java *j, const char *kind) {
  size_t length = strcspn(kind, "<[");
  const Name *outer = NULL;
  for (const Name *class = j->descriptor; class && !outer; class = class->lexical) {
    for (const Name *n = class->inner; n && !outer; n = n->next) {
      if (!n->is_static && !strncmp(n->type, kind, length) && !n->type[length] &&
          (kind[length] == '<' || !n->takes_arguments)) {
        outer = class;
      }
    }
  }
  const char *arguments = "";
  for (const Name *p = outer ? outer->parameters : NULL; p; p = p->next) {
    if (!type_variable(j, p->name)) {
      return kind;
    }
    arguments = format(j, "%s%s%s", p->name, *arguments ? "," : "", arguments);
  }
  return !*arguments ? kind
         : strchr(kind, '<')
             ? format(j, "%.*s,%s>", (int)strlen(kind) - 1, kind, arguments)
             : format(j, "%s<%s>", kind, arguments);
}

static const char *written_parameters(Java *j, const char *name, int declaration);

static const char *parameterized(Java *j, const char *name, int declaration) {
  if (declaration) {
    return written_parameters(j, name, 1);
  }
  int diamond = token_is(&j->l, "<") && after(j, ">");
  const char *kind = written_parameters(j, name, 0);
  while (!diamond && token_is(&j->l, ".") && strchr(kind, '<')) {
    /* Outer<A>.Inner<B> is the class Outer$Inner with the arguments B and A. */
    next(j);
    size_t n = strcspn(kind, "<");
    const char *inner = format(j, "%s$%s", piece(j, kind, n), identifier(j));
    const char *given = written_parameters(j, inner, 0);
    kind = format(j, "%s%s", inner, both_generics(j, given + strlen(inner), kind + n));
  }
  return diamond ? kind : inner_kind(j, kind);
}

static const char *written_parameters(Java *j, const char *name, int declaration) {
  Name *declared = declaration ? NULL : lookup(j->declared_types, name);
  const char *simple = strrchr(name, '$');
  int library = !declaration && ((declared && declared->library) ||
                                 lookup(j->own_names, simple ? simple + 1 : name));
  if (!declaration && !library && token_is(&j->l, "<")) {
    /* The arguments of a class with Java source keep their Java names as well. */
    const Name *class = class_of(j, name);
    library = class && class->home;
  }
  if (!declaration && !library) {
    name = imported_type(j, name);
  }
  if (!take(j, "<")) {
    return name;
  }
  if (!declaration && take(j, ">")) {
    return name;
  }
  /* Resolve generic function targets before adding their arguments. Android
   * callback contracts also use the raw names for opaque SDK references. */
  Name *import = declaration ? NULL : lookup(j->declared_types, name);
  if (import && import->type &&
      (collection_type(import->type) || function_type(import->type))) {
    name = import->type;
  }
  if (++j->depth > 160) {
    error(j, "type nesting too deep");
  }
  const char *prefix = name;
  do {
    if (!declaration) {
      reference(j, 0);
    }
    const char *arg;
    if (!declaration && take(j, "?")) {
      arg = "Object";
      if (take(j, "extends") || take(j, "super")) {
        qualify(j);
        arg = identifier(j);
      }
    } else {
      if (!declaration) {
        qualify(j);
      }
      arg = identifier(j);
    }
    if (declaration) {
      declare(j, &j->type_parameters, arg, NULL, 0);
      if (take(j, "extends")) {
        Name *parameter = j->type_parameters;
        qualify(j);
        reference(j, 0);
        const char *bound = identifier(j);
        if (token_is(&j->l, "<")) {
          bound = parameterized(j, bound, 0);
        }
        parameter->type = bound;
        declare(j, &parameter->interfaces, bound, NULL, 0);
        if (!comparable_kind(j, bound)) {
          arg = format(j, "%s extends %s", arg, mapped_type(j, bound));
        }
        while (take(j, "&")) {
          reference(j, 0);
          const char *other = identifier(j);
          other = token_is(&j->l, "<") ? parameterized(j, other, 0) : other;
          declare(j, &parameter->interfaces, other, NULL, 0);
          if (!comparable_kind(j, other)) {
            arg = format(j, strstr(arg, " extends ") ? "%s & %s" : "%s extends %s", arg,
                         mapped_type(j, other));
          }
        }
      }
    } else {
      if (token_is(&j->l, "<")) {
        if (after(j, ">")) {
          error(j, "expected a type argument");
        }
        arg = parameterized(j, arg, 0);
      } else {
        arg = inner_kind(j, arg);
      }
      if (!library) {
        arg = mapped_type(j, arg);
      }
      while (take(j, "[")) {
        expect(j, "]");
        arg = format(j, "%s[]", arg);
      }
    }
    prefix = format(j, "%s%c%s", prefix, prefix == name ? '<' : ',', arg);
  } while (take(j, ","));
  if (!split_type_close(&j->l)) {
    expect(j, ">");
  }
  j->depth--;
  /* R and P erase to Object in the imported JDK visitor contracts. */
  if (j->source_visitors &&
      (!strcmp(name, "$JavaTreeVisitor") || !strcmp(name, "$JavaDocTreeVisitor") ||
       !strcmp(name, "$JavaSimpleTreeVisitor") ||
       !strcmp(name, "$JavaSimpleDocTreeVisitor") ||
       !strcmp(name, "$JavaTreeScanner") || !strcmp(name, "$JavaDocTreeScanner"))) {
    return name;
  }
  return format(j, "%s>", prefix);
}

/* Takes the type of the JDK that is written with its package as one word. */
static void written_fully(Java *j) {
  if ((!token_is(&j->l, "java") && !token_is(&j->l, "javax")) || !after(j, ".") ||
      lookup(j->declared_types, j->l.token.text)) {
    return;
  }
  Lexer look = j->l;
  const char *name = look.token.text;
  size_t end = 0;
  lex_next(&look);
  while (token_take(&look, ".") && look.token.kind == TOK_NAME) {
    name = format(j, "%s.%s", name, look.token.text);
    if (*look.token.text >= 'A' && *look.token.text <= 'Z') {
      end = look.token.start;
    } else if (end) {
      break;
    }
    lex_next(&look);
  }
  if (!end) {
    return;
  }
  while (j->l.token.start < end) {
    next(j);
  }
  j->l.token.text = shipped_class(j, name);
}

static const char *type(Java *j) {
  qualify(j);
  written_fully(j);
  reference(j, 0);
  const char *name = parameterized(j, identifier(j), 0);
  while (take(j, "[")) {
    expect(j, "]");
    name = format(j, "%s[]", name);
  }
  return name;
}

static void annotation(Java *j, const char *name) {
  write_word(j, ":");
  size_t n = strlen(name);
  while (n > 2 && name[n - 1] == ']') {
    n -= 2;
  }
  const char *base = source_text(j->l.source->arena, name, n);
  Name *element = name[n] ? lookup(j->android_listeners, base) : NULL;
  write_word(j, element ? format(j, "(%s|null)", element->type) : mapped_type(j, base));
  if (name[n]) {
    write_word(j, name + n);
  }
}

static const char *initial(const char *name) {
  if (!strcmp(name, "boolean")) {
    return "false";
  }
  if (integral(name) || !strcmp(name, "long") || !strcmp(name, "float") ||
      !strcmp(name, "double")) {
    return "0";
  }
  return "null";
}

static int modifiers(Java *j);
static void skip_body(Java *j);
#include "annotations.h"

static int modifiers(Java *j) {
  static const struct {
    const char *word;
    int bit;
  } plain[] = {{"public", 1},      {"private", 2},  {"protected", 4}, {"volatile", 64},
               {"transient", 128}, {"strictfp", 0}, {"sealed", 0}};

  j->is_private = j->access = j->declares_annotation = 0;
  j->annotations = NULL;
  Name **tail = &j->annotations;
  j->abstract = j->is_final = j->is_native = j->synchronized = 0;
  int is_static = 0;
  for (;;) {
    if (take(j, "static")) {
      is_static = 1;
    } else if (take(j, "abstract")) {
      j->abstract = 1;
    } else if (take(j, "final")) {
      j->is_final = 1;
    } else if (take(j, "synchronized")) {
      j->synchronized = 1;
    } else if (take(j, "native")) {
      j->is_native = 1;
    } else if (j->descriptor && j->descriptor->is_interface &&
               token_is(&j->l, "default") && !after(j, ":") && !after(j, "-")) {
      next(j); /* The body says so, too. */
    } else if (token_is(&j->l, "@") && after(j, "interface")) {
      next(j);
      j->declares_annotation = 1;
    } else if (token_is(&j->l, "@")) {
      read_annotation(j, &tail);
    } else if (token_is(&j->l, "non") && after(j, "-")) {
      next(j);
      expect(j, "-");
      expect(j, "sealed");
    } else {
      unsigned i = 0;
      while (i < sizeof plain / sizeof *plain && !take(j, plain[i].word)) {
        i++;
      }
      if (i == sizeof plain / sizeof *plain) {
        j->is_private = (j->access & 2) != 0;
        j->access |= 8 * is_static + 16 * j->is_final + 32 * j->synchronized +
                     256 * j->is_native + 1024 * j->abstract;
        return is_static;
      }
      j->access |= plain[i].bit;
    }
  }
}

static void block(Java *j);

static int null_branch(Java *j);
static void statement(Java *j);
static const char *switch_value(Java *j, size_t start);

static void outside_argument(Java *j);

static int argument_list(Java *j, const char *first) {
  int count = 0, outside = j->outside_call;
  j->outside_call = 0;
  expect(j, "(");
  write_word(j, "(");
  if (first) {
    write_word(j, first);
    if (!token_is(&j->l, ")")) {
      write_word(j, ",");
    }
  }
  if (!token_is(&j->l, ")")) {
    for (;;) {
      count++;
      if (null_branch(j)) {
      } else if (outside) {
        outside_argument(j);
      } else {
        expression(j, NULL);
      }
      if (!take(j, ",")) {
        break;
      }
      write_word(j, ",");
    }
  }
  expect(j, ")");
  write_word(j, ")");
  return count;
}

static void arguments(Java *j) {
  argument_list(j, NULL);
}

/* Keep Java literal rules local to this frontend. A character occupies a
 * single UTF-16 code unit and participates in numeric expressions. */
static void character(Java *j, Token token) {
  const unsigned char *bytes = (const unsigned char *)token.text;
  size_t n = token.text_length;
  if (!n || n > 3 || (n == 1 && bytes[0] >= 128) ||
      (n == 2 && (bytes[0] & 0xe0) != 0xc0) || (n == 3 && (bytes[0] & 0xf0) != 0xe0)) {
    error(j, "expected one UTF-16 character");
  }
  unsigned code = n == 1 ? bytes[0] : bytes[0] & (n == 2 ? 31 : 15);
  for (size_t i = 1; i < n; i++) {
    if ((bytes[i] & 0xc0) != 0x80) {
      error(j, "invalid character literal");
    }
    code = (code << 6) | (bytes[i] & 63);
  }
  char number[16];
  snprintf(number, sizeof number, "%u", code);
  write_word(j, number);
}

static const char *number_literal(Java *j, Token t) {
  const char *text = t.text;
  int decimal = text[0] != '0' || !text[1] || !strchr("xXbB", text[1]);
  int binary = !decimal && strpbrk(text, "pP");
  next(j);
  int suffix = (decimal || binary) && j->l.token.start == t.end;
  int single = suffix && (take(j, "f") || take(j, "F"));
  int floating = single || (suffix && (take(j, "d") || take(j, "D"))) || binary ||
                 (decimal && strpbrk(text, ".eE"));
  if (binary) {
    /* A whole number of up to 53 bits times a power of two, which is exact. */
    int power;
    double whole = ldexp(frexp(t.number, &power), 53);
    power -= t.number != 0 ? 53 : power;
    for (; whole != 0 && fmod(whole, 2) == 0; power++) {
      whole /= 2;
    }
    text = format(j, "(%.0f*2**%d)", whole, power);
  }
  /* A millisecond timestamp needs more than 32 bits. Accept literal long
   * arguments only where the shared numeric representation is exact. */
  int wide = !floating && j->l.token.start == t.end && (take(j, "L") || take(j, "l"));
  if (wide && big_longs(j)) {
    long_literal_text(j, text);
    return "long";
  }
  if (wide && t.number > 9007199254740991.0) {
    source_error(j->l.source, t.start,
                 "Java: long literal outside exact numeric range");
  }
  if (single) {
    j->numeric |= 1;
    write_word(j, "$javaF32(");
  }
  if (decimal && !floating && text[0] == '0' && text[1]) {
    const char *digits = text + 1;
    while (*digits == '_') {
      digits++;
    }
    if (!*digits || digits[strspn(digits, "01234567_")]) {
      source_error(j->l.source, t.start, "Java: invalid octal literal");
    }
    append(j, "0o", 2);
    write_word(j, digits);
  } else {
    write_word(j, text);
  }
  if (single) {
    write_word(j, ")");
  }
  return wide ? "long" : single ? "float" : floating ? "double" : "int";
}

static int reified_array(Java *j, const char *element) {
  return j->class_objects || tests_arrays(j) ||
         (!integral(element) && strcmp(element, "long") && strcmp(element, "float") &&
          strcmp(element, "double") && strcmp(element, "boolean") &&
          !strchr(element, '['));
}

/* Java reference slots can hold null without widening their declared type. */
static void default_value(Java *j, const char *kind) {
  write_word(j, initial(kind));
  if (!strcmp(initial(kind), "null")) {
    write_word(j, "as unknown as");
    size_t end = strlen(kind);
    while (end > 2 && kind[end - 1] == ']') { /* Not the arrays in <...>. */
      end -= 2;
    }
    write_word(j, mapped_type(j, source_text(j->l.source->arena, kind, end)));
    write_word(j, kind + end);
  }
}

static void array_initializer(Java *j, const char *element) {
  int reified = reified_array(j, element);
  if (reified) {
    /* An Object[] can mix unrelated values and arrays of different ranks, and an array
     * of a base class different subclasses. Use the declared element type instead of
     * inferring it from the first item. */
    int object = !strcmp(element, "Object") && !lookup(j->declared_types, element);
    const char *type = object ? "<unknown>"
                       : !strchr(element, '[') && class_of(j, element)
                           ? format(j, "<%s>", mapped_type(j, element))
                           : "";
    write_word(j, format(j, "$javaArray%s(%s,", type,
                         class_object(j, format(j, "%s[]", element))));
  }
  expect(j, "{");
  /* An empty initializer has no first element to infer from. Retain the
   * Java component type for var declarations and overloaded calls. */
  int empty = token_is(&j->l, "}");
  write_word(j, empty ? "([" : "[");
  while (!token_is(&j->l, "}")) {
    if (token_is(&j->l, "null") && (after(j, ",") || after(j, "}")) &&
        !strcmp(initial(element), "null")) {
      default_value(j, element);
      next(j);
    } else {
      expression(j, element);
    }
    if (!take(j, ",")) {
      break;
    }
    write_word(j, ",");
  }
  expect(j, "}");
  write_word(j, "]");
  if (empty) {
    size_t end = strcspn(element, "[");
    const char *base = source_text(j->l.source->arena, element, end);
    write_word(j, format(j, " as %s%s[])", mapped_type(j, base), element + end));
  }
  if (reified) {
    write_word(j, ")");
  }
}

/* Insert a numeric conversion only after both operands are known. Keep the
 * generated offsets of the original operands valid for diagnostic mapping. */
/* The type parameter NAME of this method, of its class or of a class around it. */
static const Name *type_variable(Java *j, const char *name) {
  const Name *found = lookup(j->type_parameters, name);
  for (Name *class = j->descriptor; class && !found; class = class->lexical) {
    found = lookup(class->around, name);
  }
  return found;
}

/* The field NAME among MEMBERS. A method there can have the name of an inherited one.
 */
static Name *own_field(Name *members, const char *name) {
  Name *field = named_member(members, name, 0);
  return field && !field->is_method ? field : NULL;
}

static void move_arms(Java *j, size_t from, size_t added);

static void wrap(Java *j, size_t start, const char *prefix, const char *suffix) {
  size_t n = strlen(prefix), end = j->length;
  j->helpers += start ? 0 : n;
  Source *normalized = j->normalized;
  j->normalized = NULL;
  append(j, prefix, n);
  j->normalized = normalized;
  memmove(j->buffer + start + n, j->buffer + start, end - start);
  memcpy(j->buffer + start, prefix, n);
  move_arms(j, start, n);
  for (SourcePosition *p = normalized ? normalized->arena->positions : NULL;
       p && p->generated == normalized && p->offset >= start; p = p->previous) {
    p->offset += n;
    SourcePoints *block = p->earlier;
    for (size_t i = block ? block->count : 0; i && block->points[i - 1].offset >= start;
         i--) {
      block->points[i - 1].offset += n;
    }
  }
  write_word(j, suffix);
}

#include "boxes.h"

static int integral(const char *name) {
  return !strcmp(name, "int") || !strcmp(name, "byte") || !strcmp(name, "short") ||
         !strcmp(name, "char");
}

/* Whether a value of KIND is an object of the program for a functional interface of the
 * JDK. The object has its method, and not the class of a lambda. */
static int functional_object(Java *j, const char *target, const char *kind) {
  if (!target || !*kind || function_type(kind)) {
    return 0;
  }
  Name *wanted = class_of(j, target), *given = class_of(j, kind);
  int function = function_type(target) || (!wanted && !strcmp(target, "Runnable"));
  /* A class of a bound library that extends one of the Java library. */
  return given &&
         (function || (wanted && !wanted->prefix && given->prefix && wanted != given));
}

static void convert(Java *j, size_t start, const char *target, const char *from) {
  if (functional_object(j, target, from)) {
    wrap(j, start, "(", " as any)");
  }
  if (target &&
      (plain_kind(target) || (box_object(j, from) && unboxed_kind(j, target)))) {
    const char *plain = unbox(j, start, from);
    from = plain ? plain : from;
  }
  const char *number = target ? number_box(j, target, from) : NULL;
  if (number) {
    if (strcmp(unboxed_kind(j, number), from)) {
      convert(j, start, unboxed_kind(j, number), from);
    }
    wrap(j, start, box_maker(j, number), ")");
    return;
  }
  if (target && !*from && object_kind(j, target)) {
    j->boxes |= 1;
    wrap(j, start, format(j, "$boxNumber('%s',", target), ")");
    return;
  }
  /* Graphics callback results can be null. Keep their Java reference value
   * when assigning to a local with a non-null TypeScript storage type. */
  if (j->graphics && target && graphics_kind(j, target)) {
    wrap(j, start, "(", ")!");
    return;
  }
  if (target && !strcmp(target, "long") && integral(from)) {
    return;
  }
  if (target && !strcmp(target, "long")) {
    if (strcmp(from, "long") || !big_longs(j)) {
      j->longs = 1;
      wrap(j, start, "$longFrom(", ")");
    }
    return;
  }
  if (target && !strcmp(from, "long") && plain_kind(target) && big_longs(j)) {
    j->longs |= integral(target);
    wrap(j, start, integral(target) ? "$longInt(" : "Number(", ")");
    from = integral(target) ? "int" : "double";
  }
  if (target &&
      ((!strcmp(from, "boolean") &&
        (integral(target) || !strcmp(target, "double") || !strcmp(target, "float"))) ||
       (!strcmp(target, "boolean") &&
        (integral(from) || !strcmp(from, "double") || !strcmp(from, "float"))))) {
    error(j, "forbidden boolean conversion");
  }
  if (target && unboxed_kind(j, target)) {
    return;
  }
  if (!target || (!strcmp(target, from) && strcmp(target, "int"))) {
    return;
  }
  if (!strcmp(target, "float")) {
    j->numeric |= 1;
    wrap(j, start, "$javaF32(", ")");
  } else if (integral(target)) {
    if (!strcmp(from, "double") || !strcmp(from, "float")) {
      j->numeric |= 2;
      wrap(j, start, "$javaI32(", ")");
    }
    if (!strcmp(target, "byte")) {
      wrap(j, start, "((", ") << 24 >> 24)");
    } else if (!strcmp(target, "short")) {
      wrap(j, start, "((", ") << 16 >> 16)");
    } else if (!strcmp(target, "char")) {
      wrap(j, start, "((", ") & 65535)");
    } else {
      wrap(j, start, "((", ") | 0)");
    }
  }
}

#include "longs.h"
static const char *storage_type(Java *j, const char *kind);
#include "elements.h"

static const char *operation_with_range(Java *j, int minimum, int *bounded);

/* The function that a numeric kind needs to become text, with its parenthesis. */
static const char *text_function(Java *j, const char *kind) {
  int direct;
  if (!strcmp(kind, "$caught") || throwable_named(j, kind) ||
      throwable_base(j, class_of(j, kind), &direct)) {
    j->error_text = 1;
    return "$errorText(";
  }
  if (!strcmp(kind, "char")) {
    return "String.fromCharCode(";
  }
  if (!strcmp(kind, "float")) {
    j->boxes |= 1;
    return "$floatText(";
  }
  if (!strcmp(kind, "double")) {
    j->boxes |= 1;
    return "$builderDecimal(";
  }
  return NULL;
}

static int number_text(Java *j, size_t start, const char *kind) {
  const char *function = text_function(j, kind);
  if (function) {
    wrap(j, start, function, ")");
  }
  return function != NULL;
}

/* Whether the value written since START is or begins with a text literal. Then the
 * other operand of + is added as text, also when it is null. */
static int literal_text(Java *j, size_t start) {
  while (start < j->length && j->buffer[start] == ' ') {
    start++;
  }
  return start < j->length && j->buffer[start] == '"';
}

static const char *operation(Java *j, int minimum) {
  int bounded;
  return operation_with_range(j, minimum, &bounded);
}

/* A closing delimiter on its own line participates in the common indent.
 * Strip incidental whitespace before interpreting the Java escapes. */
static void text_block(Java *j, Token token) {
  const char *p = token.text, *end = p + token.text_length;
  while (p < end && strchr(" \t\f", *p)) {
    p++;
  }
  if (p == end || !strchr("\r\n", *p)) {
    error(j, "expected a line break after the text block opener");
  }
  if (*p++ == '\r' && p < end && *p == '\n') {
    p++;
  }
  size_t indent = SIZE_MAX;
  const char *first = p;
  for (;;) {
    const char *line = p;
    while (p < end && strchr(" \t\f", *p)) {
      p++;
    }
    if ((p == end || !strchr("\r\n", *p)) && (size_t)(p - line) < indent) {
      indent = p - line;
    }
    while (p < end && !strchr("\r\n", *p)) {
      p++;
    }
    if (p == end) {
      break;
    }
    if (*p++ == '\r' && p < end && *p == '\n') {
      p++;
    }
  }
  append(j, "\"", 1);
  p = first;
  while (p < end) {
    const char *line = p;
    while (p < end && !strchr("\r\n", *p)) {
      p++;
    }
    const char *last = p;
    while (last > line && strchr(" \t\f", last[-1])) {
      last--;
    }
    int continued = 0;
    for (const char *q =
             line + (indent < (size_t)(last - line) ? indent : (size_t)(last - line));
         q < last; q++) {
      if (*q == '\\') {
        if (++q == last) {
          continued = 1;
          break;
        }
        if (*q == 's') {
          append(j, " ", 1);
        } else {
          append(j, q - 1, 2);
        }
      } else {
        if (*q == '"') {
          append(j, "\\", 1);
        }
        append(j, q, 1);
      }
    }
    if (p < end) {
      if (!continued) {
        append(j, "\\n", 2);
      }
      if (*p++ == '\r' && p < end && *p == '\n') {
        p++;
      }
    }
  }
  write_word(j, "\"");
}

static void switch_body(Java *j, int as_expression);
static const char *signature_type(Java *j);

/* Imported and fully qualified SDK types must select the same slot. */
static const char *dispatch_type(Java *j, const char *type) {
  if (!j->android_types || !type) {
    return type;
  }
  size_t n = strcspn(type, "[");
  const char *key = type[n] ? source_text(j->l.source->arena, type, n) : type;
  Name *ref = lookup(j->android_types, key);
  return ref ? format(j, "%s%s", ref->type, type + n) : type;
}

static Name *resolve_method(Java *j, Name *method, const char *argument, int count) {
  for (Name *m = method; m; m = lookup(m->next, method->name)) {
    if (m->arity == count && argument && m->signature &&
        !strcmp(argument, m->signature)) {
      return m;
    }
  }
  if (argument && count == 1) {
    Name *base = lookup(j->declared_types, argument);
    for (unsigned depth = 0; base && base->base && depth < 160; depth++) {
      for (Name *m = method; m; m = lookup(m->next, method->name)) {
        if (m->signature && !strcmp(m->signature, dispatch_type(j, base->base))) {
          return m;
        }
      }
      base = lookup(j->declared_types, base->base);
    }
    for (Name *m = method; m; m = lookup(m->next, method->name)) {
      if (m->signature &&
          ((!strcmp(argument, "int") && !strcmp(m->signature, "Integer")) ||
           (!strcmp(argument, "Integer") && !strcmp(m->signature, "int")))) {
        return m;
      }
    }
    if (!strcmp(argument, "String")) {
      for (Name *m = method; m; m = lookup(m->next, method->name)) {
        if (m->signature && !strcmp(m->signature, "CharSequence")) {
          return m;
        }
      }
    }
    for (Name *m = method; m; m = lookup(m->next, method->name)) {
      if (m->signature && !strcmp(m->signature, "Object")) {
        return m;
      }
    }
  }
  error(j, count == 1 ? "no applicable single-argument overload"
                      : "no applicable overload");
  return NULL;
}

static Name *resolve_arity(Java *j, Name *method, int count) {
  for (Name *m = method; m; m = lookup(m->next, method->name)) {
    if (m->arity == count) {
      return m;
    }
  }
  error(j, format(j, "no overload of %s with %d arguments", method->name, count));
  return NULL;
}

static Name *bound_type(Java *j, const char *kind) {
  if (!j->bound_types) {
    return NULL;
  }
  const char *args = strchr(kind, '<');
  return lookup(j->bound_types,
                args ? source_text(j->l.source->arena, kind, args - kind) : kind);
}

static Name *bound_member(Name *owner, const char *name, int call) {
  for (Name *m = owner ? lookup(owner->members, name) : NULL; m;
       m = lookup(m->next, name)) {
    if ((m->signature != NULL) == call) {
      return m;
    }
  }
  return NULL;
}

/* An import alias protects generated helpers from shadowing. Java reflection
 * and run-time type markers still identify the original declaration. */
static const char *unaliased(Java *j, const char *name) {
  for (Name *alias = j->import_aliases; alias; alias = alias->next) {
    if (!strcmp(alias->type, name)) {
      return alias->name;
    }
  }
  return name;
}

static Name *reified_declaration(Java *j, const char *name) {
  return lookup(j->declared_types, unaliased(j, name));
}

static Name *functional_method(Java *j, const char *target);
static void library_argument(Java *j, Name *method, const char *parameter, size_t start,
                             size_t end, const char *kind);

#include "members.h"

static int primitive_kind(const char *kind);

/* An argument for code in another language, which knows plain numbers only. */
static void outside_argument(Java *j) {
  size_t start = j->length;
  if (lambda_parameters(j) != LAMBDA_NONE) {
    expression(j, NULL);
    return;
  }
  const char *kind = operation(j, 2);
  if (holds_box(j, kind) || (!primitive_kind(kind) && strcmp(kind, "String") &&
                             !strchr(kind, '[') && !class_of(j, kind))) {
    j->wrappers = 1;
    wrap(j, start, "$plain(", ")");
  }
}

#include "method_references.h"
#include "library_results.h"
#include "storage_names.h"
#include "objects_members.h"

/* The arguments of the method that the functional interface KIND has. */
static void function_arguments(Java *j, const char *kind) {
  const Name *method = functional_method(j, kind);
  expect(j, "(");
  write_word(j, "(");
  for (const Name *p = method ? method->arguments : NULL; !token_is(&j->l, ")");
       p = p ? p->next : NULL) {
    if (!null_branch(j)) {
      expression(j, p ? p->type : NULL);
    }
    if (take(j, ",")) {
      write_word(j, ",");
    }
  }
  expect(j, ")");
  write_word(j, ")");
}

static const char *member_call(Java *j, Name *method, int imported) {
  size_t start = j->length;
  Name *typed = method;
  while (typed && typed->by_arity) {
    typed = lookup(typed->next, method->name);
  }
  if (!typed) {
    int count = argument_list(j, NULL);
    Name *resolved = resolve_arity(j, method, count);
    wrap(j, start, resolved->overload, "");
    return resolved->type;
  }
  expect(j, "(");
  write_word(j, "(");
  size_t value = j->length;
  const char *types = NULL;
  int count = 0;
  if (!token_is(&j->l, ")")) {
    do {
      if (count) {
        write_word(j, ",");
      }
      const char *kind = dispatch_type(j, operation(j, 2));
      types = count ? format(j, "%s,%s", types, kind) : kind;
      count++;
    } while (take(j, ","));
  }
  expect(j, ")");
  if (imported) {
    Name *slot = NULL;
    for (Name *m = method; m; m = lookup(m->next, method->name)) {
      if (m->signature && !strcmp(m->signature, types ? types : "")) {
        slot = m;
        break;
      }
      if (m->signature && !strcmp(m->signature, "*")) {
        slot = m;
      }
    }
    wrap(j, start, slot ? slot->overload : method->name, ")");
    return slot ? slot->type : "";
  }
  Name *resolved = resolve_arity(j, method, count);
  if (!resolved->by_arity) {
    resolved = resolve_method(j, method, types, count);
    if (count == 1) {
      convert(j, value, resolved->signature, types);
    }
  }
  wrap(j, start, resolved->overload, ")");
  return resolved->type;
}

static const char *class_marker(Java *j, const char *name, int declaration);

static const char *android_type_test(Java *j, const char *name) {
  Name *binding = lookup(j->declared_types, name);
  const char *owner = binding ? binding->type : name;
  const StyleSpan *style = style_span(j, name);
  if (style) {
    return format(j, "value instanceof %s", style_type(j, style));
  }
  const HealthSample *sample = health_sample(owner);
  if (sample) {
    return format(j, "value instanceof %s", health_sample_type(j, sample));
  }
  int exercise = exercise_kind(owner);
  if (exercise) {
    return format(j, "value instanceof %s", exercise_type(j, exercise));
  }
  int speech = speech_kind(owner);
  if (speech) {
    return format(j, "value instanceof %s", speech_type(j, speech));
  }
  const ExerciseGoal *goal = exercise_goal(owner);
  if (goal) {
    return format(j, "value instanceof %s", goal_type(j, goal));
  }
  if (goal_base(owner) >= 0) {
    return format(j, "value instanceof %s", goal_base_type(j, goal_base(owner)));
  }
  if (half_owner(j, name)) {
    return format(j, "value instanceof %s", half_type(j));
  }
  int graphics = graphics_kind(j, name);
  if (graphics) {
    return format(j, "value instanceof %s", graphics_type(j, graphics));
  }
  const SparseArrayType *sparse = sparse_array(j, name);
  if (sparse) {
    j->sparse |= sparse->flag;
    return format(j, "value instanceof %s", sparse->type);
  }
  return NULL;
}

/* The simple name of the functional interface of the JDK that NAME is, or NULL. */
static const char *tested_function(Java *j, const char *name) {
  const Name *import = lookup(j->declared_types, name);
  const JavaFn *fn = function_type(import && import->type ? import->type : name);
  if (!fn && (import || strcmp(name, "Runnable") || class_of(j, name))) {
    return NULL;
  }
  const char *simple = strrchr(name, '.');
  return simple ? simple + 1 : name;
}

static const char *type_test(Java *j, const char *name) {
  const char *android = android_type_test(j, name);
  if (android) {
    return android;
  }
  if (!strcmp(name, "String")) {
    return "typeof value === 'string'";
  }
  if (!strcmp(name, "boolean")) {
    return "typeof value === 'boolean'";
  }
  if (!strcmp(name, "Object")) {
    return "value != null";
  }
  if (unboxed_kind(j, name) || number_class(j, name)) {
    if (!strcmp(name, "Boolean")) {
      return "typeof value === 'boolean'";
    }
    j->boxes |= 1;
    return format(j, "$boxIs('%s',value)", name);
  }
  if (!strcmp(name, "CharSequence") && !lookup(j->declared_types, name)) {
    return format(j,
                  "typeof value === 'string' || (typeof value === 'object' && value "
                  "!== null && %s in value)",
                  class_marker(j, name, 0));
  }
  if (name[strlen(name) - 1] == ']') {
    return format(j, "$isArray(value, %s)", class_object(j, name));
  }
  const char *base = source_text(j->l.source->arena, name, strcspn(name, "<"));
  const Name *import = lookup(j->declared_types, base);
  const JavaFn *fn = function_type(import && import->type ? import->type : base);
  const char *function = tested_function(j, base);
  if (function) {
    /* A lambda, or an object of a class that has the method. */
    const char *has =
        format(j, "value != null && typeof (value as any).%s === 'function'",
               fn ? fn->method : "run");
    return !tests_functions(j)
               ? has
               : format(j, "value instanceof $KnownFn ? value.kind === '%s' : %s",
                        function, has);
  }
  if (comparable_kind(j, base)) {
    return "typeof value === 'string' || typeof value === 'number' || typeof value === "
           "'bigint' || typeof value === 'boolean' || (value !== null && typeof value "
           "=== 'object' && typeof (value as any).compareTo === 'function')";
  }
  const char *mark = class_marker(j, base, 0);
  const char *throwable = throwable_named(j, base);
  Name *class = throwable ? NULL : class_of(j, base);
  if (class && class->prefix && error_kind(j, base)) {
    throwable = class->name;
  }
  if (throwable) {
    /* The errors of the engine have no marks, and those of a library only some. */
    return format(j,
                  "typeof value === 'object' && value !== null && (%s in value || "
                  "$thrown(value) && %s)",
                  mark, caught_test(j, "value", throwable));
  }
  /* A value of a library can be callable as well. */
  return format(j, "value != null && (value as any)[%s] === true", mark);
}

static const char java_marks[] = ".{}\"'/\\`";

/* Both scans use the same lexical boundaries on CPU and GPU. A dot
 * matters only for selector lookahead. The lexer owns whole literals and
 * comments, including any marks inside them. */
static size_t next_mark(const Java *j, size_t pos, int selectors) {
  const Source *source = j->l.source;
  if (!j->source_marks) {
    return pos + strcspn(source->text + pos, selectors ? java_marks : java_marks + 1);
  }
  while (pos < source->length) {
    uint32_t bits = j->source_marks[pos / 32] >> (pos % 32);
    if (!bits) {
      pos += 32 - pos % 32;
      continue;
    }
    /* The nonzero suffix starts at pos, so its trailing zeros count the
     * bytes before the next marked character. */
    pos += __builtin_ctz(bits);
    if (selectors || source->text[pos] != '.') {
      return pos;
    }
    pos++;
  }
  return source->length;
}

#include "class_objects.h"
#include "throwables.h"
#include "arrays.h"
#include "math_calls.h"
#include "pipelines.h"

static const char *fn_static(Java *j) {
  if (j->l.token.kind != TOK_NAME ||
      (!token_is(&j->l, "java") && !lookup(j->declared_types, j->l.token.text))) {
    return NULL;
  }
  static const char *fn[] = {
      "java.util.function.IntUnaryOperator",    "java.util.function.LongUnaryOperator",
      "java.util.function.DoubleUnaryOperator", "java.util.function.Function",
      "java.util.function.UnaryOperator",       "java.util.function.Predicate",
      "java.util.function.BinaryOperator"};
  for (int i = 0; i < 7; i++) {
    Lexer look;
    const char *name = sdk_call(j, fn[i], &look);
    if (!name) {
      continue;
    }
    if (i < 5    ? strcmp(name, "identity")
        : i == 5 ? (strcmp(name, "isEqual") && strcmp(name, "not"))
                 : (strcmp(name, "minBy") && strcmp(name, "maxBy"))) {
      return NULL;
    }
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->functions |= 1;
    write_word(j, "$makeFn");
    argument_list(j, format(j, "'%s'", name));
    return fn[i];
  }
  return NULL;
}

#include "buffers.h"
#include "sequences.h"
#include "priority.h"
#include "futures.h"
#include "bit_sets.h"
#include "hex_format.h"
#include "string_format.h"
#include "console.h"
#include "java_text.h"
#include "objects.h"
#include "comparators.h"
#include "network_values.h"
#include "management.h"
#include "wrappers.h"
#include "factories.h"
#include "maps.h"
#include "vectors.h"
#include "geometry.h"
#include "calendar.h"
#include "sql_dates.h"
#include "swing_text.h"
#include "awt.h"
#include "swing.h"
#include "atomics.h"
#include "printing.h"
#include "events.h"
#include "text_hits.h"
#include "builders.h"
#include "finalization.h"

static void class_declaration(Java *j, Name *nested, int local, const char *anonymous,
                              int arity);

static const char *static_owner(Java *j) {
  return j->descriptor->is_interface ? format(j, "$static$%s", j->owner) : j->owner;
}

/* Resolve a qualified SDK constructor once before asking each adapter.
 * A declaration in the source always wins over an imported SDK class. */
static const char *sdk_constructor(Java *j) {
  if (!token_is(&j->l, "new")) {
    return NULL;
  }
  Lexer look = j->l;
  lex_next(&look);
  if (look.token.kind != TOK_NAME) {
    return NULL;
  }
  const char *owner = look.token.text;
  Name *import = lookup(j->declared_types, owner);
  if (import) {
    if (!import->type) {
      return NULL;
    }
    owner = import->type;
  } else if (!builder_type(j, owner) && strcmp(owner, "java") &&
             strcmp(owner, "javax") && strcmp(owner, "org") && strcmp(owner, "com") &&
             strcmp(owner, "android") && !half_owner(j, owner) &&
             !graphics_kind(j, owner) && !style_span(j, owner) &&
             !rfc822_kind(j, owner) && !rs_packer(j, owner) && !rs_vector(j, owner) &&
             !rs_matrix(j, owner) && !sparse_array(j, owner)) {
    return NULL;
  }
  lex_next(&look);
  while (token_take(&look, ".") && look.token.kind == TOK_NAME) {
    owner = format(j, "%s.%s", owner, look.token.text);
    lex_next(&look);
  }
  const char *arities = diagnostic_arities(owner);
  if (arities && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->diagnostics = j->throwables = 1;
    write_word(j, "new $Diagnostic");
    int count = argument_list(j, format(j, "'%s'", owner));
    if (count > 4 || !strchr(arities, '0' + count)) {
      error(j, "invalid Java diagnostic exception constructor");
    }
    return owner;
  }
  const IoErrorType *io_error = io_error_type(owner);
  if (io_error && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->io_errors = j->throwables = 1;
    write_word(j, "new $IoError");
    int count = argument_list(j, format(j, "'%s','%s'", owner, io_error->family));
    if (count > 3 || !strchr(io_error->arities, '0' + count)) {
      error(j, "invalid Java I/O exception constructor");
    }
    return owner;
  }
  if (half_owner(j, owner) && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    write_word(j, format(j, "new %s", half_type(j)));
    half_arguments(j, "C");
    return owner;
  }
  int mail = rfc822_kind(j, owner);
  if (mail && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    write_word(j, format(j, "new %s", rfc822_type(j, mail)));
    if (argument_list(j, NULL) != (mail == RFC_TOKEN ? 3 : 0)) {
      error(j, "invalid RFC 822 constructor");
    }
    return owner;
  }
  int graphics = graphics_kind(j, owner);
  if (graphics && token_is(&look, "(")) {
    graphics_constructor(j, graphics, look);
    return owner;
  }
  const StyleSpan *style = style_span(j, owner);
  if (style && token_is(&look, "(")) {
    style_constructor(j, style, look);
    return owner;
  }
  const HealthSample *sample = health_sample(owner);
  if (sample && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    write_word(j, format(j, "new %s", health_sample_type(j, sample)));
    exercise_arguments(j, sample->signature);
    return owner;
  }
  int exercise = exercise_kind(owner);
  if (exercise && token_is(&look, "(")) {
    exercise_constructor(j, exercise, look);
    return owner;
  }
  int speech = speech_kind(owner);
  if (speech && token_is(&look, "(")) {
    speech_constructor(j, owner, speech, look);
    return owner;
  }
  int span = span_kind(owner);
  if ((span == SPAN_MUTABLE || span == SPAN_IMMUTABLE) && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    write_word(j, format(j, "new %s", span_type(j, span)));
    if (argument_list(j, NULL) != 1) {
      error(j, "expected one span source");
    }
    return owner;
  }
  if (splitter_type(owner) && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    expect(j, "(");
    write_word(j, format(j, "new %s(", enable_splitter(j)));
    const char *delimiter = operation(j, 2);
    if ((integral(delimiter) && strcmp(delimiter, "char")) ||
        !strcmp(delimiter, "float") || !strcmp(delimiter, "double")) {
      error(j, "SimpleStringSplitter requires a char delimiter");
    }
    expect(j, ")");
    write_word(j, ")");
    return owner;
  }
  if (prescribed_type(owner) && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    write_word(j, format(j, "new %s", enable_segments(j)));
    if (argument_list(j, NULL) != 1) {
      error(j, "PrescribedSegmentFinder requires one array of boundaries");
    }
    return owner;
  }
  const ExerciseGoal *goal = exercise_goal(owner);
  if (goal && token_is(&look, "(")) {
    goal_constructor(j, goal, look);
    return owner;
  }
  int geometry = print_geometry(owner);
  if (geometry && token_is(&look, "(")) {
    print_geometry_constructor(j, geometry, look);
    return owner;
  }
  const SparseArrayType *sparse = sparse_array(j, owner);
  if (sparse && (token_is(&look, "(") || (!sparse->value && token_is(&look, "<")))) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    owner = parameterized(j, owner, 0);
    write_word(j, format(j, "new %s", sparse_storage(j, sparse, owner)));
    if (argument_list(j, NULL) > 1) {
      error(j, "sparse array constructor takes at most one capacity");
    }
    return owner;
  }
  if (rs_packer(j, owner) && token_is(&look, "(")) {
    rs_packer_constructor(j, look);
    return owner;
  }
  int matrix = rs_matrix(j, owner);
  if (matrix && token_is(&look, "(")) {
    rs_matrix_constructor(j, matrix, look);
    return owner;
  }
  Name *vector = rs_vector(j, owner);
  if (vector && token_is(&look, "(")) {
    rs_constructor(j, vector, look);
    return owner;
  }
  if (!strcmp(owner, "java.util.BitSet") && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->bits = j->pipelines = 1;
    write_word(j, "new $JavaBits");
    arguments(j);
    return owner;
  }
  if (logging_type(owner) && token_is(&look, "(") &&
      strcmp(owner, "java.util.logging.Logger") &&
      strcmp(owner, "java.util.logging.LogManager") &&
      strcmp(owner, "java.util.logging.Level") &&
      strcmp(owner, "java.util.logging.Formatter") &&
      strcmp(owner, "java.util.logging.Handler")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->logging = 1;
    const char *type = logging_type(owner);
    write_word(j, format(j, "new %s", type));
    if (!strcmp(type, "$LogHandler")) {
      argument_list(j, format(j, "'%s'", owner + 18));
    } else {
      arguments(j);
    }
    return owner;
  }
  if (xml_transform_type(owner) && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->streams |= STREAM_VIEWS | STREAM_OCTETS;
    j->xml_dom = j->xml_transform = 1;
    write_word(j, format(j, "new %s", xml_transform_type(owner)));
    arguments(j);
    return owner;
  }
  if (naming_type(owner) && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->naming = 1;
    const char *parent = naming_parent(owner);
    if (parent) {
      write_word(j, "$namingProblem");
      if (argument_list(j, format(j, "'%s','%s'", owner, parent)) > 1) {
        error(j, "expected at most one naming exception message");
      }
    } else {
      if (!strcmp(owner, "javax.naming.NamingSecurityException")) {
        error(j, "cannot instantiate abstract NamingSecurityException");
      }
      write_word(j, format(j, "new %s", naming_type(owner)));
      arguments(j);
    }
    return owner;
  }
  if (midi_type(owner) && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->midi = j->maps = j->sequences = 1;
    write_word(j, format(j, "new %s", midi_type(owner)));
    arguments(j);
    return owner;
  }
  if (image_stream_type(owner) && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->streams |= STREAM_VIEWS | STREAM_OCTETS;
    j->image_stream = j->buffers = 1;
    write_word(j, format(j, "new %s", image_stream_type(owner)));
    arguments(j);
    return owner;
  }
  if (image_param_type(owner) && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->image_param = 1;
    enable_images(j);
    write_word(j, format(j, "new %s", image_param_type(owner)));
    arguments(j);
    return owner;
  }
  if (serial_type(owner) && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->serial_rows = 1;
    write_word(j, format(j, "new %s", serial_type(owner)));
    arguments(j);
    return owner;
  }
  if (locale_type(owner) && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->locales = 1;
    write_word(j, format(j, "new %s", locale_type(owner)));
    arguments(j);
    return owner;
  }
  if (scan_type(owner) && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->scan = 1;
    write_word(j, format(j, "new %s", scan_type(owner)));
    arguments(j);
    return owner;
  }
  if (text_format_type(owner) && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->text_format = 1;
    write_word(j, format(j, "new %s", text_format_type(owner)));
    arguments(j);
    return owner;
  }
  if (net_type(j, owner) && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    enable_network_values(j);
    write_word(j, format(j, "new %s", net_type(j, owner)));
    arguments(j);
    return owner;
  }
  if (management_type(owner) && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    enable_management(j);
    write_word(j, format(j, "new %s", management_type(owner)));
    arguments(j);
    return owner;
  }
  if (xml_stax_type(owner) && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    if (xml_stax_io_type(owner)) {
      j->streams |= STREAM_VIEWS | STREAM_OCTETS;
      j->xml_stax_io = 1;
    }
    j->xml_stax = 1;
    write_word(j, format(j, "new %s", xml_stax_type(owner)));
    arguments(j);
    return owner;
  }
  if (xml_sax_type(owner) && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->xml_sax = j->throwables = 1;
    write_word(j, format(j, "new %s", xml_sax_type(owner)));
    arguments(j);
    return owner;
  }
  if ((!strcmp(owner, "java.awt.image.BufferedImage") ||
       !strcmp(owner, "java.awt.image.ComponentColorModel") ||
       !strcmp(owner, "java.awt.image.IndexColorModel") ||
       !strcmp(owner, "java.awt.image.DirectColorModel")) &&
      token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    enable_images(j);
    if (!strcmp(owner, "java.awt.image.IndexColorModel")) {
      j->images |= 2;
    }
    if (!strcmp(owner, "java.awt.image.ComponentColorModel")) {
      j->images |= 4;
    }
    write_word(j, format(j, "new %s", image_type(owner)));
    arguments(j);
    return owner;
  }
  if (sample_type(owner) == 2 && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    enable_samples(j);
    write_word(j, "new $Samples");
    argument_list(j, format(j, "'%s'", owner + 15));
    return owner;
  }
  if ((!strcmp(owner, "java.util.IntSummaryStatistics") ||
       !strcmp(owner, "java.util.LongSummaryStatistics") ||
       !strcmp(owner, "java.util.DoubleSummaryStatistics")) &&
      token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->pipelines = 1;
    write_word(j, "new $Statistics");
    argument_list(j, owner[10] == 'I'   ? "'Int'"
                     : owner[10] == 'D' ? "'Double'"
                                        : "'Long'");
    return owner;
  }
  int arity = util_error_arity(owner);
  if (arity >= 0 && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->util_errors = j->throwables = 1;
    write_word(j, "new $UtilError");
    int count = argument_list(j, format(j, "'%s'", owner + 10));
    if (count > arity ||
        (count < arity && strcmp(owner, "java.util.IllformedLocaleException"))) {
      error(j, "invalid java.util exception constructor");
    }
    return owner;
  }
  if (sql_error_type(owner) && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->sql_errors = j->throwables = 1;
    write_word(j, "new $SQLException");
    argument_list(j, format(j, "'%s'", owner));
    return owner;
  }
  if (!strcmp(owner, "javax.sql.rowset.RowSetMetaDataImpl") && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->rows = 1;
    write_word(j, "new $RowMeta");
    arguments(j);
    return owner;
  }
  if ((!strcmp(owner, "javax.imageio.metadata.IIOMetadataNode") ||
       !strcmp(owner, "javax.xml.transform.dom.DOMSource") ||
       !strcmp(owner, "javax.xml.transform.dom.DOMResult")) &&
      xml_dom_type(owner) && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->xml_dom = 1;
    write_word(j, format(j, "new %s", xml_dom_type(owner)));
    arguments(j);
    return owner;
  }
  if (tree_type(owner) && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->trees = 1;
    write_word(j, format(j, "new %s", tree_type(owner)));
    arguments(j);
    return owner;
  }
  int bank = data_buffer_type(owner);
  if (bank >= 0 && bank < 6 && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    enable_data_buffers(j);
    write_word(j, "new $DataBuffer");
    argument_list(j, format(j, "%d", bank));
    return owner;
  }
  if (builder_type(j, owner) && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->builders = 1;
    write_word(j, "new $Builder");
    arguments(j);
    return owner;
  }
  if (!strcmp(owner, "java.util.Vector")) {
    Lexer end = look;
    if (token_take(&end, "<") && token_take(&end, "Object") &&
        !lookup(j->declared_types, "Object") && token_take(&end, ">") &&
        token_is(&end, "(")) {
      while (j->l.token.start < end.token.start) {
        next(j);
      }
      j->sequences = 1;
      write_word(j, "new $Sequence");
      argument_list(j, "'Vector'");
      return owner;
    }
  }
  if (token_is(&look, "<")) {
    const char *sequence = sequence_constructor(j, owner, look);
    if (sequence) {
      return sequence;
    }
  }
  if (!strncmp(owner, "java.util.concurrent.atomic.", 28)) {
    return atomic_constructor(j, owner, look);
  }
  if (swing_text_type(owner)) {
    return swing_text_constructor(j, owner, look);
  }
  if (!strcmp(owner, "java.util.concurrent.CompletableFuture")) {
    if (token_take(&look, "<")) {
      if (look.token.kind == TOK_NAME) {
        lex_next(&look);
      }
      if (!token_take(&look, ">")) {
        return NULL;
      }
    }
    if (!token_is(&look, "(")) {
      return NULL;
    }
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->threads = j->futures = 1;
    write_word(j, "new $Future");
    arguments(j);
    return owner;
  }
  if (sync_type(owner) && token_is(&look, "(")) {
    while (j->l.token.start < look.token.start) {
      next(j);
    }
    j->threads = j->synchronizers = 1;
    write_word(j, format(j, "new %s", sync_type(owner)));
    arguments(j);
    return owner;
  }
  if (awt_type(owner)) {
    return awt_constructor(j, owner, look);
  }
  if (!strncmp(owner, "java.awt.geom.", 14)) {
    return geometry_constructor(j, owner, look);
  }
  if (!strncmp(owner, "javax.print.", 12)) {
    return print_constructor(j, owner, look);
  }
  if (swing_type(j, owner) == 2) {
    return swing_constructor(j, owner, look);
  }
  return event_constructor(j, owner, look);
}

/* A stream of random numbers, for which the generator has no method either. */
static const char *random_stream(Java *j, size_t start, const char *kind,
                                 const char *name) {
  if (find_member(j, kind, name, 1) || !find_member(j, kind, "nextDouble", 1)) {
    return NULL;
  }
  const char *made =
      declare_qualified(j, "java.util.stream.RandomStreams", "RandomStreams");
  const char *result = !strcmp(name, "ints")    ? "IntStream"
                       : !strcmp(name, "longs") ? "LongStream"
                                                : "DoubleStream";
  result = made ? declare_qualified(j, format(j, "java.util.stream.%s", result), result)
                : NULL;
  if (!result) {
    return NULL;
  }
  expect(j, "(");
  write_word(j, " as any");
  int count = 0;
  while (!token_is(&j->l, ")")) {
    count++;
    write_word(j, ",");
    expression(j, !strcmp(name, "ints")    ? "int"
                  : !strcmp(name, "longs") ? "long"
                                           : "double");
    if (!take(j, ",")) {
      break;
    }
  }
  expect(j, ")");
  /* The class there has a method for each number of arguments. */
  wrap(j, start, format(j, "%s.%s%d(", made, name, count), ")");
  return result;
}

/* The stream of a collection in library/. Collections have no method for it, which
 * would bring the classes of streams into every program with a list. */
static const char *collection_stream(Java *j, size_t start, const char *kind,
                                     const char *name) {
  if (!token_is(&j->l, "(") || !uses_library(j)) {
    return NULL;
  }
  if (!strcmp(name, "ints") || !strcmp(name, "longs") || !strcmp(name, "doubles")) {
    return random_stream(j, start, kind, name);
  }
  int splits = !strcmp(name, "spliterator");
  if ((!splits && strcmp(name, "stream") && strcmp(name, "parallelStream")) ||
      find_member(j, kind, name, 1)) {
    return NULL;
  }
  size_t length = strcspn(kind, "<");
  int streams = length >= 6 && !strncmp(kind + length - 6, "Stream", 6);
  Name *iterator = class_of(j, kind) ? find_member(j, kind, "iterator", 1) : NULL;
  Name *next = iterator ? find_member(j, iterator->type, "next", 1) : NULL;
  const char *stream =
      !splits ? declare_qualified(j, "java.util.stream.Stream", "Stream")
      : streams
          ? declare_qualified(j, "java.util.stream.StreamSupport", "StreamSupport")
          : declare_qualified(j, "java.util.Spliterators", "Spliterators");
  const char *result =
      splits ? declare_qualified(j, "java.util.Spliterator", "Spliterator") : stream;
  if (!next || !stream || !result) {
    return NULL;
  }
  expect(j, "(");
  expect(j, ")");
  if (splits && streams) {
    /* Stream, BaseStream, IntStream, LongStream or DoubleStream. */
    const char *simple = piece(j, kind, length - 6), *dot = strrchr(simple, '.');
    simple = dot ? dot + 1 : simple;
    wrap(j, start, format(j, "%s.$all%s(", stream, simple), ")");
    return *simple && strcmp(simple, "Base")
               ? find_member(j, stream, format(j, "$all%s", simple), 1)->type
               : format(j, "%s<%s>", result, boxed(next->type));
  }
  const char *made = format(j, "%s<%s>", result, boxed(next->type));
  wrap(j, start,
       format(
           j, "%s(",
           typed_arguments(j, format(j, splits ? "%s.$of" : "%s.over", stream), made)),
       ")");
  return made;
}

/* The stream of java.io that method NAME of a helper gives, or NULL. */
static const char *file_stream_method(Java *j, const char *name) {
  static const char *const types[][6] = {
      {"java.io.InputStream", "getBinaryStream", "getAsciiStream", "readBinaryStream",
       "readAsciiStream", "getInputStream"},
      {"java.io.InputStream", "getByteStream", "openStream", "getResourceAsStream",
       "getErrorStream"},
      {"java.io.Reader", "getCharacterStream", "readCharacterStream", "getReader",
       "getNCharacterStream", "readNCharacterStream"},
      {"java.io.OutputStream", "setBinaryStream", "setAsciiStream", "getOutputStream"},
      {"java.io.Writer", "setCharacterStream", "getWriter"}};
  for (size_t i = 0; i < sizeof types / sizeof *types; i++) {
    for (int k = 1; k < 6 && types[i][k]; k++) {
      if (!strcmp(name, types[i][k])) {
        return declare_qualified(j, types[i][0], types[i][0] + 8);
      }
    }
  }
  return NULL;
}

/* The stream that method NAME of a class of the JDK gives, or NULL. */
static const char *stream_method(Java *j, const char *kind, const char *name) {
  static const struct {
    const char *name, *element;
  } methods[] = {{"results", "java.util.regex.MatchResult"},
                 {"findAll", "java.util.regex.MatchResult"},
                 {"splitAsStream", "String"},
                 {"tokens", "String"},
                 {"lines", "String"}};

  if (!token_is(&j->l, "(")) {
    return NULL;
  }
  const char *stream = file_stream_method(j, name);
  if (stream) {
    return stream;
  }
  if (!strcmp(kind, "java.net.URI") || !strcmp(kind, "java.net.URL") ||
      !strcmp(kind, "URI") || !strcmp(kind, "URL")) {
    static const char *const texts[] = {
        "getScheme",      "getPath",         "getRawPath",     "getQuery",
        "getRawQuery",    "getFragment",     "getRawFragment", "getAuthority",
        "getHost",        "getRawAuthority", "getUserInfo",    "getRawUserInfo",
        "toASCIIString",  "getProtocol",     "getFile",        "getRef",
        "toExternalForm", "toString"};
    for (size_t i = 0; i < sizeof texts / sizeof *texts; i++) {
      if (!strcmp(name, texts[i])) {
        return "String";
      }
    }
  }
  if (class_of(j, kind) || !uses_library(j)) {
    return NULL;
  }
  for (size_t i = 0; i < sizeof methods / sizeof *methods; i++) {
    if (!strcmp(name, methods[i].name)) {
      return format(j, "java.util.stream.Stream<%s>", methods[i].element);
    }
  }
  return !strcmp(kind, "java.util.BitSet") && !strcmp(name, "stream")
             ? "java.util.stream.IntStream"
             : NULL;
}

/* A stream from a class of the JDK becomes one of the streams in library/. */
static const char *library_stream(Java *j, size_t start, const char *kind) {
  size_t length = strcspn(kind, "<");
  const char *owner = kind[length] ? piece(j, kind, length) : kind;
  if (strncmp(kind, "java.util.stream.", 17) || !pipeline_kind(owner) ||
      !uses_library(j)) {
    return kind;
  }
  const char *stream = declare_qualified(j, owner, owner + 17);
  if (!stream) {
    return kind;
  }
  wrap(j, start, format(j, "%s.over(", stream), " as any)");
  return strcmp(owner + 17, "Stream")
             ? stream
             : format(j, "%s%s", stream, kind[length] ? kind + length : "<any>");
}

/* Arrays.asList gives the list of java.util in library/, if this file uses that one,
 * and Arrays.stream the streams there. */
static void list_of_array(Java *j) {
  Lexer look;
  const char *name =
      token_is(&j->l, "Arrays") ? sdk_call(j, "java.util.Arrays", &look) : NULL;
  if (name && !strcmp(name, "asList") && uses_library(j) &&
      declare_qualified(j, "java.util.ArrayList", "ArrayList")) {
    j->l.token.text = "ArrayList";
  } else if (name && !strcmp(name, "spliterator") && uses_library(j)) {
    const char *parts = declare_qualified(j, "java.util.Spliterators", "Spliterators");
    j->l.token.text = parts ? parts : j->l.token.text;
  } else if (name && !strcmp(name, "stream") && uses_library(j)) {
    const char *streams =
        declare_qualified(j, "java.util.stream.ArrayStreams", "ArrayStreams");
    j->l.token.text = streams ? streams : j->l.token.text;
  }
}

/* The class NAME, written from VALUE on, before one of its members. */
static void start_class_of_field(Java *j, size_t value, const char *name) {
  Name *class = token_is(&j->l, ".") ? class_of(j, name) : NULL;
  if (class && class->lazy) {
    Lexer look = j->l;
    lex_next(&look);
    const char *written = piece(j, j->buffer + value, j->length - value);
    const char *started = started_class(
        j, class, named_member(class->members, look.token.text, 0), written);
    if (started != written) {
      j->length = value;
      write_word(j, started);
    }
  }
}

/* A default method that joins the function of type KIND with another one. */
static const char *joined_function(Java *j, const char *kind, const JavaFn *fn,
                                   const char *name) {
  int then = !strcmp(name, "andThen"), before = !strcmp(name, "compose");
  if (!then && !before && strcmp(name, "and") && strcmp(name, "or")) {
    return NULL;
  }
  const char *target = kind;
  int gives = *fn->result == '$'; /* Function and its relatives give a value. */
  if (gives && then) {
    target = format(j, "java.util.function.Function<%s,Object>",
                    fn_arg(j, kind, fn->result));
  } else if (gives && before) {
    Lexer look = j->l;
    lex_next(&look);
    const char *from = "Object";
    if (token_take(&look, "(") && look.token.kind == TOK_NAME) {
      const char *written = look.token.text;
      lex_next(&look);
      from = look.token.kind == TOK_NAME ? written : from;
    }
    target =
        format(j, "java.util.function.Function<%s,%s>", from, fn_arg(j, kind, fn->a));
    kind = format(j, "java.util.function.Function<%s,%s>", from,
                  fn_arg(j, kind, fn->result));
  }
  write_word(j, format(j, ".%s(",
                       then && !strcmp(fn->method, "accept") ? "chainConsumer" : name));
  expect(j, "(");
  j->written = NULL;
  j->open_lambda = gives && then;
  expression(j, target);
  expect(j, ")");
  write_word(j, ")");
  if (!gives || !then) {
    return kind;
  }
  const char *made = j->written && *j->written ? boxed(j->written) : "Object";
  return fn->b ? format(j, "java.util.function.BiFunction<%s,%s,%s>",
                        fn_arg(j, kind, fn->a), fn_arg(j, kind, fn->b), made)
               : format(j, "java.util.function.Function<%s,%s>", fn_arg(j, kind, fn->a),
                        made);
}

static const char *operand(Java *j, int *bounded) {
  *bounded = 0;
  size_t primary_start = j->length;
  int type_qualifier = 0, nullable_array = 0, chained = 0;
  int kept = j->keeps_element;
  Element element;
  j->keeps_element = 0;
  list_of_array(j);
  system_stream(j);
  qualify(j);
  Token t = j->l.token;
  const char *kind = "";
  const ThrowableType *throwable = NULL;
  const char *sdk_type = array_call(j);
  t = j->l.token;
  if (!sdk_type) {
    sdk_type = print_view(j);
  }
  if (!sdk_type) {
    sdk_type = locale_call(j);
  }
  if (!sdk_type) {
    sdk_type = scan_call(j);
  }
  if (!sdk_type) {
    sdk_type = text_format_call(j);
  }
  if (!sdk_type) {
    sdk_type = xml_transform_call(j);
  }
  if (!sdk_type) {
    sdk_type = logging_call(j);
  }
  if (!sdk_type) {
    sdk_type = text_hit_call(j);
  }
  if (!sdk_type) {
    sdk_type = awt_multicast_call(j);
  }
  if (!sdk_type) {
    sdk_type = border_factory(j);
  }
  if (!sdk_type) {
    sdk_type = xml_stax_call(j);
  }
  if (!sdk_type) {
    sdk_type = java_math_call(j);
  }
  if (!sdk_type) {
    sdk_type = xml_dom_cast(j);
  }
  if (!sdk_type) {
    sdk_type = affine_factory(j);
  }
  if (!sdk_type) {
    sdk_type = style_call(j);
  }
  if (!sdk_type) {
    sdk_type = bit_set_call(j);
  }
  if (!sdk_type) {
    sdk_type = hex_format_call(j);
  }
  if (!sdk_type) {
    sdk_type = java_text_call(j);
  }
  if (!sdk_type) {
    sdk_type = objects_call(j);
  }
  if (!sdk_type) {
    sdk_type = system_call(j);
  }
  if (!sdk_type) {
    sdk_type = audio_field(j);
  }
  if (!sdk_type) {
    sdk_type = network_call(j);
  }
  if (!sdk_type) {
    sdk_type = management_call(j);
  }
  if (!sdk_type) {
    sdk_type = wrapper_call(j);
  }
  if (!sdk_type) {
    sdk_type = wrapper_constant(j);
  }
  if (!sdk_type) {
    sdk_type = future_call(j);
  }
  if (!sdk_type) {
    sdk_type = factory_call(j);
  }
  if (!sdk_type) {
    sdk_type = fn_static(j);
  }
  if (!sdk_type) {
    sdk_type = comparator_call(j);
  }
  if (!sdk_type) {
    sdk_type = xml_factory_call(j);
  }
  if (!sdk_type) {
    sdk_type = pipeline_call(j);
  }
  if (!sdk_type && token_is(&j->l, "javax")) {
    Lexer end;
    const char *method = sdk_call(j, "javax.sql.rowset.RowSetProvider", &end);
    if (method && !strcmp(method, "newFactory")) {
      while (j->l.token.start < end.token.start) {
        next(j);
      }
      expect(j, "(");
      expect(j, ")");
      j->rows = 1;
      write_word(j, "new $RowFactory()");
      sdk_type = "javax.sql.rowset.RowSetFactory";
    }
  }

  if (!sdk_type && (token_is(&j->l, "java") || token_is(&j->l, "ColorSpace"))) {
    Lexer look;
    const char *name = sdk_call(j, "java.awt.color.ColorSpace", &look);
    if (name && !strcmp(name, "getInstance")) {
      while (j->l.token.start < look.token.start) {
        next(j);
      }
      enable_images(j);
      write_word(j, "$colorSpace");
      arguments(j);
      sdk_type = "java.awt.color.ColorSpace";
    }
  }
  if (!sdk_type && (token_is(&j->l, "java") || token_is(&j->l, "ColorModel"))) {
    Lexer look;
    const char *name = sdk_call(j, "java.awt.image.ColorModel", &look);
    if (name && !strcmp(name, "getRGBdefault")) {
      while (j->l.token.start < look.token.start) {
        next(j);
      }
      enable_images(j);
      write_word(j, "$defaultColor");
      expect(j, "(");
      expect(j, ")");
      sdk_type = "java.awt.image.ColorModel";
    }
  }
  if (!sdk_type && (token_is(&j->l, "java") || token_is(&j->l, "Raster"))) {
    Lexer look;
    const char *name = sdk_call(j, "java.awt.image.Raster", &look);
    if (name &&
        (!strcmp(name, "createRaster") || !strcmp(name, "createWritableRaster") ||
         !strcmp(name, "createBandedRaster") ||
         !strcmp(name, "createInterleavedRaster") ||
         !strcmp(name, "createPackedRaster"))) {
      while (j->l.token.start < look.token.start) {
        next(j);
      }
      enable_rasters(j);
      write_word(j, "$raster");
      argument_list(j, format(j, "'%s'", name));
      sdk_type = !strcmp(name, "createRaster") ? "java.awt.image.Raster"
                                               : "java.awt.image.WritableRaster";
    }
  }
  if (!sdk_type && (token_is(&j->l, "java") || token_is(&j->l, "DataBuffer"))) {
    Lexer look;
    const char *method = sdk_call(j, "java.awt.image.DataBuffer", &look);
    if (method && !strcmp(method, "getDataTypeSize")) {
      while (j->l.token.start < look.token.start) {
        next(j);
      }
      enable_data_buffers(j);
      write_word(j, "$dataBits");
      arguments(j);
      sdk_type = "int";
    }
  }
  if (!sdk_type) {
    sdk_type = sdk_constructor(j);
  }
  if (!sdk_type) {
    sdk_type = vector_call(j);
  }
  if (!sdk_type) {
    sdk_type = buffer_call(j);
  }
  if (!sdk_type) {
    sdk_type = calendar_call(j);
  }
  if (!sdk_type) {
    sdk_type = sdk_expression(j);
  }
  if (!sdk_type) {
    sdk_type = super_object_call(j, primary_start);
  }
  if (sdk_type) {
    kind = sdk_type;
  } else if (token_is(&j->l, "ServiceLoader") &&
             !lookup(j->declared_types, "ServiceLoader") && after(j, ".")) {
    service_loader(j);
  } else if (token_is(&j->l, "getClass") && after(j, "(")) {
    next(j);
    write_word(j, "this");
    kind = object_class(j, primary_start, j->owner, 0);
  } else if (own_monitor_call(j)) {
    const char *name = j->l.token.text;
    next(j);
    write_word(j, "this");
    monitor_member(j, primary_start, name);
    kind = "void";
  } else if (own_object_call(j)) {
    const char *name = j->l.token.text;
    next(j);
    write_word(j, "this");
    kind = object_member(j, primary_start, own_kind(j, j->descriptor), name);
  } else if (literal_ahead(j)) {
    reference(j, 1);
    const char *name = type(j);
    expect(j, ".");
    expect(j, "class");
    write_word(j, class_object(j, name));
    kind = format(j, "Class<%s>", boxed(name));
  } else if (token_is(&j->l, "Class") && !lookup(j->declared_types, "Class") &&
             after(j, ".")) {
    next(j);
    expect(j, ".");
    expect(j, "forName");
    write_word(j, "$forName");
    arguments(j);
    kind = "Class";
  } else if (token_is(&j->l, "(")) {
    Lexer look = j->l;
    lex_next(&look);
    if (token_is(&look, "javax") && !lookup(j->locals, "javax")) {
      Lexer path = look;
      const char *owner = path.token.text;
      lex_next(&path);
      while (token_take(&path, ".") && path.token.kind == TOK_NAME) {
        owner = format(j, "%s.%s", owner, path.token.text);
        lex_next(&path);
      }
      if (token_is(&path, ")") && !strcmp(owner, "javax.sql.rowset.BaseRowSet")) {
        while (j->l.token.start < path.token.start) {
          next(j);
        }
        expect(j, ")");
        size_t start = j->length;
        operation(j, 14);
        j->rows = 1;
        wrap(j, start,
             "((v:any)=>{if(v!==null&&!(v instanceof $CachedRows))throw new "
             "Error('ClassCastException');return v as $CachedRows;})(",
             ")");
        return owner;
      }
    }
    const char *cast = look.token.text;
    if (look.token.kind == TOK_NAME && !lookup(j->locals, cast) &&
        (lookup(j->declared_types, cast) || !strcmp(cast, "String") ||
         !strcmp(cast, "Object") || !strcmp(cast, "boolean") ||
         (!strcmp(cast, "CharSequence") && !lookup(j->declared_types, cast)))) {
      lex_next(&look);
      if (token_is(&look, ")") || token_is(&look, "<")) {
        next(j);
        cast = type(j);
        expect(j, ")");
        size_t start = j->length;
        if (lambda_parameters(j) != LAMBDA_NONE) {
          expression(j, cast);
          return cast;
        }
        const char *from = operation(j, 14);
        if (any_kind(j, cast) && holds_number(j, from)) {
          convert(j, start, cast, from);
          return cast;
        }
        if (function_type(imported_type(j, piece(j, cast, strcspn(cast, "<"))))) {
          /* A lambda is an object of the interface that its use names. */
          wrap(j, start, "(", format(j, "as any as %s)", mapped_type(j, cast)));
          return cast;
        }
        const char *prefix =
            format(j,
                   "((value: unknown) => { if (value !== null && !(%s)) throw new "
                   "Error('ClassCastException'); return value as %s; })(",
                   type_test(j, cast), mapped_type(j, cast));
        wrap(j, start, prefix, ")");
        return cast;
      }
    }
    Lexer bracket = look;
    lex_next(&bracket);
    if (reference_cast(j) && !lookup(j->locals, cast) &&
        (!numeric_rank(cast) || token_is(&bracket, "["))) {
      next(j);
      cast = type(j);
      expect(j, ")");
      size_t start = j->length;
      if (lambda_parameters(j) != LAMBDA_NONE) {
        expression(j, cast);
        return cast;
      }
      const char *from = operation(j, 14);
      Name *class = class_of(j, cast);
      if ((class && class->prefix) || comparable_kind(j, cast) ||
          type_variable(j, piece(j, cast, strcspn(cast, "[<")))) {
        /* Types of a library describe its values, so no check is needed to read them.
         * Java itself does not check a cast to a type parameter. */
        wrap(j, start, "(", format(j, "as any as %s)", mapped_type(j, cast)));
      } else if (number_class(j, cast) && any_kind(j, from)) {
        cast_box(j, start, cast);
      } else if (unboxed_kind(j, cast) && !unboxed_kind(j, from)) {
        if (plain_kind(from)) {
          convert(j, start, cast, from);
        } else {
          cast_box(j, start, cast);
        }
      } else if (cast[strlen(cast) - 1] == ']' || strchr(cast, '<') ||
                 !strcmp(from, cast)) {
        size_t n = strcspn(cast, "[");
        wrap(j, start, "(",
             format(j, "as any as %s%s)", mapped_type(j, piece(j, cast, n)), cast + n));
      } else {
        wrap(j, start,
             format(j,
                    "((value: unknown) => { if (value !== null && !(%s)) throw new "
                    "Error('ClassCastException'); return value as %s; })(",
                    type_test(j, cast), mapped_type(j, cast)),
             ")");
      }
      return cast;
    }
    if (look.token.kind == TOK_NAME &&
        (integral(cast) || !strcmp(cast, "float") || !strcmp(cast, "double"))) {
      next(j);
      next(j);
      expect(j, ")");
      size_t start = j->length;
      int in_range;
      const char *from = operation_with_range(j, 14, &in_range);
      if (any_kind(j, from)) {
        cast_box(j, start, boxed(cast));
        from = boxed(cast);
      }
      /* For validated readings the ordinary integer conversion already
       * truncates toward zero and maps NaN to zero. Only an out-of-range
       * value needs the saturating floating-point conversion first. */
      convert(j, start, cast, in_range && integral(cast) ? "int" : from);
      return cast;
    }
    if (token_is(&look, "long")) {
      lex_next(&look);
      if (token_is(&look, ")")) {
        next(j);
        next(j);
        next(j);
        size_t start = j->length;
        const char *from = operation(j, 14);
        if (holds_box(j, from)) {
          from = unbox(j, start, from);
        }
        if (!strcmp(from, "double") || !strcmp(from, "float")) {
          j->longs = 1;
          wrap(j, start, "$toLong(", ")");
        }
        return "long";
      }
    }
    next(j);
    write_word(j, "(");
    kind = operation(j, 2);
    expect(j, ")");
    write_word(j, ")");
  } else if (token_is(&j->l, "-") || token_is(&j->l, "+") || token_is(&j->l, "!") ||
             token_is(&j->l, "~") || token_is(&j->l, "++") || token_is(&j->l, "--")) {
    size_t start = j->length;
    write_word(j, t.text);
    next(j);
    size_t value = j->length;
    j->keeps_element = t.text[1] != 0;
    kind = operation(j, 14);
    if (t.text[1]) {
      const Element *changed = changed_element(j);
      const char *name = piece(j, j->buffer + value, j->length - value);
      if (*kind) {
        j->length = start;
        write_word(j, name);
        step_place(j, start, changed, kind, t.text, 1);
      }
    } else if (holds_box(j, kind)) {
      kind = unbox(j, value, kind);
    }
    if (!strcmp(kind, "long") && !t.text[1] && big_longs(j)) {
      /* A minus before a small number stays. */
      if (*t.text != '-' || j->last.kind != TOK_NUMBER || j->buffer[value] == '(' ||
          j->buffer[j->length - 1] == 'n') {
        j->longs = 1;
        j->buffer[start] = ' ';
        if (*t.text != '+') {
          wrap(j, start, *t.text == '-' ? "$longSub(0," : "$longSub(-1,", ")");
        }
      }
      return kind;
    }
    if (!strcmp(t.text, "~") && !strcmp(kind, "long")) {
      j->buffer[start] = '-';
      wrap(j, start, "(", "- 1)");
    }
    if (!strcmp(t.text, "-") && integral(kind)) {
      wrap(j, start, "((", ") | 0)");
      return "int";
    }
    return !strcmp(t.text, "!") ? "boolean" : kind;
  } else if (take(j, "switch")) {
    write_word(j, "(() => {");
    kind = switch_value(j, t.start);
    write_word(j, "})()");
  } else if (token_is(&j->l, "new") && (throwable = throwable_constructor(j))) {
    construct_throwable(j, throwable);
    kind = throwable->name;
  } else if (take(j, "new")) {
    qualify(j);
    reference(j, 1);
    const char *name = parameterized(j, identifier(j), 0);
    if (take(j, "[")) {
      kind = format(j, "%s[]", name);
      if (take(j, "]")) {
        while (take(j, "[")) {
          expect(j, "]");
          name = kind;
          kind = format(j, "%s[]", name);
        }
        array_initializer(j, name);
      } else if (sized_grid(j)) {
        j->grids = 1;
        size_t at = j->length;
        do {
          if (take(j, "]")) {
            name = format(j, "%s[]", name);
            continue;
          }
          if (j->length != at) {
            write_word(j, ",");
            kind = format(j, "%s[]", kind);
          }
          expression(j, "int");
          expect(j, "]");
        } while (take(j, "["));
        kind = format(j, "%s%s", name, strchr(kind, '['));
        wrap(j, at, "($grid([",
             format(j, "], 0, %s) as %s)", initial(name), storage_type(j, kind)));
      } else {
        if (reified_array(j, name)) {
          write_word(j, format(j, "$javaArray(%s,", class_object(j, kind)));
        }
        j->new_arrays = 1;
        write_word(j, format(j, "$newArray<%s>(", mapped_type(j, name)));
        expression(j, "int");
        expect(j, "]");
        write_word(
            j, format(j, ", %s)",
                      !strcmp(initial(name), "null") ? "null as any" : initial(name)));
        if (reified_array(j, name)) {
          write_word(j, ")");
        }
      }
    } else {
      if (!strchr(name, '<') && !strcmp(j->last.text, ">") && j->expected &&
          strchr(j->expected, '<')) {
        name = diamond(j, name, j->expected);
      }
      Name *created = lookup(j->declared_types, name), *class = class_of(j, name);
      size_t args = j->length;
      int lambda, arity = count_arguments(j, &lambda);
      int library = class && class->prefix;
      int raw = class && !library && !strchr(name, '<') && strcmp(j->last.text, ">");
      arity += construct(j, name,
                         library                 ? bound_instance(j, class)
                         : class && class->outer ? outer_instance(j, class->outer)
                                                 : NULL);
      const char *factory = j->factory;
      if (take(j, "{")) {
        // An anonymous constructor forwards the evaluated argument list to
        // the superclass. Its lexical environment captures surrounding locals.
        const char *arguments_text =
            source_text(j->l.source->arena, j->buffer + args, j->length - args);
        j->length = args;
        write_word(j, "new (");
        class_declaration(j, NULL, 1, name, arity);
        write_word(j, ")");
        write_word(j, arguments_text);
        capture_instance(j, args, 0);
      } else if (library && factory) {
        wrap(j, args, format(j, "%s.%s", library_value(j, class), factory), "");
      } else if (library) {
        const char *storage = mapped_type(j, name);
        wrap(j, args,
             format(j, "new %s%s", library_value(j, class),
                    strchr(storage, '<') ? strchr(storage, '<') : ""),
             "");
      } else {
        const char *ctor =
            !strcmp(name, "RuntimeException") || !strcmp(name, "Exception")
                ? "Error"
                : written_class_value(j, name);
        wrap(j, args, format(j, "new %s", raw ? raw_arguments(j, class, ctor) : ctor),
             "");
        if (created && created->lazy) {
          wrap(j, args, format(j, "(() => { %s.$initialize(); return ", ctor),
               "; })()");
        }
      }
      const char *entry =
          uses_library(j) && stream_base(j, name) ? stream_entry(j, name) : NULL;
      if (entry) {
        wrap(j, args, entry, ")");
      }
      if (j->finalization && created) {
        wrap(j, args, "$register(", ")");
      }
      kind = name;
    }
  } else if (take(j, "System")) {
    expect(j, ".");
    if (j->finalization && j->in_main && take(j, "gc")) {
      collect_garbage(j);
    } else if (take(j, "gc")) {
      j->system |= 4;
      write_word(j, "$Reference.$collect");
      arguments(j);
    } else if (take(j, "runFinalization")) {
      write_word(j, j->finalization ? "$runFinalization()" : "undefined");
      expect(j, "(");
      expect(j, ")");
    } else {
      int to_error = take(j, "err");
      if (!to_error) {
        expect(j, "out");
      }
      kind = print_call(j, to_error);
    }
  } else if (t.kind == TOK_NUMBER) {
    kind = number_literal(j, t);
  } else if (t.kind == TOK_STRING) {
    if (j->l.source->text[t.start] == '\'') {
      character(j, t);
      kind = "char";
    } else {
      if (t.end - t.start >= 6 && !memcmp(j->l.source->text + t.start, "\"\"\"", 3)) {
        text_block(j, t);
      } else {
        append(j, j->l.source->text + t.start, t.end - t.start);
      }
      kind = "String";
    }
    next(j);
  } else if (t.kind == TOK_NAME && (sdk_type = scoped_name(j, t.text))) {
    kind = sdk_type;
    t.kind = TOK_END;
    if (j->library_member) {
      library_result(j, primary_start, kind);
    }
  } else if (t.kind == TOK_NAME) {
    Name *n = lookup(j->locals, t.text);
    if (!n && (n = named_member(j->members, t.text, after(j, "(")))) {
      write_word(j, n->is_static ? static_owner(j) : "this");
      write_word(j, ".");
    }
    if (n) {
      kind = n->type;
      nullable_array = n->nullable_array;
    } else if (token_is(&j->l, "true") || token_is(&j->l, "false")) {
      kind = "boolean";
    } else if (token_is(&j->l, "this") || token_is(&j->l, j->owner)) {
      kind = j->owner;
    } else if ((n = lookup(j->static_imports, t.text))) {
      write_word(j, imported_type(j, n->type));
      write_word(j, ".");
      n = NULL;
    } else if (after(j, ".")) {
      reference(j, 1);
      kind = t.text;
    }
    const char *name = identifier(j);
    if (n && n->overload) {
      kind = member_call(j, n, 0);
    } else {
      Name *owner = !n ? lookup(j->declared_types, name) : NULL;
      const Name *nested = !n && !owner && strchr(name, '$') && token_is(&j->l, ".")
                               ? class_of(j, name)
                               : NULL;
      type_qualifier = owner && token_is(&j->l, ".");
      size_t value = j->length;
      if (owner && owner->is_interface && token_is(&j->l, ".")) {
        write_word(j, format(j, "$static$%s", name));
      } else if (owner && owner->library) {
        write_word(j, library_value(j, owner->library));
      } else if (nested && nested->home) {
        write_word(j, library_value(j, (Name *)nested));
      } else {
        write_word(j, owner ? imported_type(j, name)
                            : property(n, name, token_is(&j->l, "(")));
      }
      if (!n && !lookup(j->static_imports, t.text)) {
        start_class_of_field(j, value, name);
      }
    }
  } else {
    error(j, "expected an expression");
  }
  /* Array references may be null at a Java call boundary. Dereferencing
   * one checks the receiver at the access, never when passing the value. */
  if (nullable_array && (token_is(&j->l, "[") || token_is(&j->l, "."))) {
    write_word(j, "!");
  }
  /* A listener can receive null. Preserve it through forwarding and only
   * dereference the event on an actual member access. */
  if (kind && token_is(&j->l, ".") && strlen(kind) >= 5 &&
      !strcmp(kind + strlen(kind) - 5, "Event")) {
    Name *import = lookup(j->declared_types, kind);
    if (awt_callback_type(import ? import->type : kind)) {
      write_word(j, "!");
    }
  }
  if (kind && j->source_visitors && token_is(&j->l, ".") && source_node_type(kind)) {
    write_word(j, "!");
  }
  const HealthUnit *reading = NULL;
  for (;;) {
    kind = library_stream(j, primary_start, kind);
    const HealthUnit *previous_reading = reading;
    reading = NULL;
    if (token_is(&j->l, "(")) {
      arguments(j);
    } else if (strchr(kind, '[') && take(j, "[")) {
      if (!chained) {
        element_start(j, &element, trimmed(j, primary_start, j->length));
      }
      size_t at = j->length;
      expression(j, "int");
      expect(j, "]");
      kind = piece(j, kind, strlen(kind) - 2);
      element_index(j, &element, trimmed(j, at, j->length), kind);
      chained = token_is(&j->l, "[") && strchr(kind, '[');
      if (chained) {
        continue;
      }
      int changes = changes_element(j) || (kept && !token_is(&j->l, "."));
      j->length = primary_start;
      write_word(j, changes ? element.plain : element.read);
      if (changes) {
        element.end = j->length;
        j->element = source_alloc(j->l.source->arena, sizeof element);
        *j->element = element;
      }
    } else if (take(j, "[")) {
      write_word(j, "[");
      expression(j, "int");
      expect(j, "]");
      write_word(j, "]");
      kind = "";
    } else if (take(j, ".")) {
      if (take(j, "new")) {
        /* The receiver becomes the enclosing instance of an inner class. */
        const char *inner = nested_class(j, class_of(j, kind), j->l.token.text, 0);
        if (!inner) {
          error(j, "expected an inner class");
        }
        next(j);
        const char *receiver =
            piece(j, j->buffer + primary_start, j->length - primary_start);
        j->length = primary_start;
        if (token_is(&j->l, "<")) {
          inner = parameterized(j, inner, 0);
        }
        write_word(j, "new");
        write_word(j, mapped_type(j, inner));
        construct(j, inner, receiver);
        kind = inner;
        continue;
      }
      const char *name = identifier(j);
      /* A module export reached through a type name is not an Object method.
       * Subsequent members operate on the value returned by that export. */
      int instance = !type_qualifier;
      type_qualifier = 0;
      if (token_is(&j->l, "(") && ((!strcmp(name, "getClass") && after(j, ")")) ||
                                   (!strcmp(name, "getDeclaringClass") &&
                                    class_of(j, kind) && class_of(j, kind)->is_enum))) {
        kind = object_class(j, primary_start, kind, name[3] == 'D');
        continue;
      }
      if (!strcmp(name, "clone") && token_is(&j->l, "(") && after(j, ")") &&
          copied_object(j, kind)) {
        kind = copy_object(j, primary_start);
        continue;
      }
      const char *stream =
          instance ? collection_stream(j, primary_start, kind, name) : NULL;
      if (stream) {
        kind = stream;
        continue;
      }
      const char *order =
          instance ? own_comparator(j, primary_start, kind, name) : NULL;
      if (order) {
        kind = order;
        continue;
      }
      if (instance &&
          (!strcmp(kind, "java.lang.TypeNotPresentException") ||
           !strcmp(kind, "TypeNotPresentException")) &&
          !strcmp(name, "typeName") && token_is(&j->l, "(")) {
        write_word(j, ".missingType");
        arguments(j);
        kind = "String";
        continue;
      }
      if (instance && j->util_errors && util_error_arity(kind) >= 0 &&
          !strcmp(name, "getConversion") && token_is(&j->l, "(")) {
        write_word(j, ".getConversion");
        arguments(j);
        kind = !strcmp(kind, "java.util.UnknownFormatConversionException") ? "String"
                                                                           : "char";
        continue;
      }
      if (instance && j->amounts && java_profile() != JAVA_JDK) {
        Name *ref = lookup(j->android_types, kind);
        if (ref && !strcmp(ref->type, "java.time.Duration")) {
          write_word(j, "!");
        }
      }
      if (instance && j->scan) {
        Name *ref = lookup(j->android_types, kind);
        if (ref && !strcmp(ref->type, "java.util.regex.Matcher")) {
          write_word(j, "!");
        }
      }
      if (instance && (j->exercises || j->health_samples) && token_is(&j->l, "(")) {
        Name *binding = lookup(j->declared_types, kind);
        const char *owner = binding ? binding->type : kind;
        int exercise = exercise_kind(owner);
        const HealthSample *sample = health_sample(owner);
        const char *result = sample     ? health_sample_getter(j, sample, name)
                             : exercise ? exercise_member(j, exercise, name)
                                        : NULL;
        if (result) {
          /* Sample constructors bound the reading, including its unit
           * value. A standalone unit or a route altitude is unrestricted. */
          if (sample && !strcmp(name, sample->getter)) {
            *bounded = sample->signature[0] == 'D';
            if (sample->unit) {
              reading = health_unit(j, result);
            }
          } else if ((exercise == LOCATION && (!strcmp(name, "getLatitude") ||
                                               !strcmp(name, "getLongitude"))) ||
                     (exercise == SEGMENT &&
                      !strcmp(name, "getRateOfPerceivedExertion"))) {
            *bounded = 1;
          }
          kind = result;
          continue;
        }
      }
      if (instance && j->speech && token_is(&j->l, "(")) {
        Name *binding = lookup(j->declared_types, kind);
        const char *owner = binding ? binding->type : kind;
        int speech = speech_kind(owner);
        const char *result = speech ? speech_member(j, speech, owner, name) : NULL;
        if (result) {
          kind = result;
          continue;
        }
      }
      if (instance && j->style_spans && token_is(&j->l, "(")) {
        const StyleSpan *style = style_span(j, kind);
        if (style) {
          const char *result = style_member(j, style, name);
          if (result) {
            kind = result;
            continue;
          }
        }
      }
      if (instance && j->spans && token_is(&j->l, "(")) {
        Name *declared = reified_declaration(j, kind);
        int span = span_kind(declared ? declared->type : kind);
        if (span == SPAN_MUTABLE || span == SPAN_IMMUTABLE) {
          const char *result = span_instance(j, span, name);
          if (result) {
            kind = result;
            continue;
          }
        }
      }
      if (instance && (j->text_utils & TEXT_SPLITTER) && token_is(&j->l, "(")) {
        Name *declared = lookup(j->declared_types, kind);
        if (splitter_type(declared ? declared->type : kind) ||
            sdk_string_iterator(j, kind)) {
          write_word(j, format(j, ".%s", name));
          arguments(j);
          kind = !strcmp(name, "next")       ? "String"
                 : !strcmp(name, "iterator") ? simple_splitter
                 : !strcmp(name, "hasNext")  ? "boolean"
                                             : "void";
          continue;
        }
      }
      if (instance && j->half && half_owner(j, kind) && token_is(&j->l, "(")) {
        const char *result = half_member(j, name);
        if (result) {
          kind = result;
          continue;
        }
      }
      if (instance && j->graphics) {
        int graphics = graphics_kind(j, kind);
        if (graphics) {
          write_word(j, "!");
        }
        const char *result = graphics ? graphics_member(j, graphics, name) : NULL;
        if (result) {
          kind = result;
          continue;
        }
      }
      if (instance && j->health_goals && token_is(&j->l, "(")) {
        Name *declared = lookup(j->declared_types, kind);
        const ExerciseGoal *goal = exercise_goal(declared ? declared->type : kind);
        const char *result = goal ? goal_getter(j, goal, name) : NULL;
        if (result) {
          kind = result;
          continue;
        }
      }
      if (instance && j->health_units && token_is(&j->l, "(")) {
        const HealthUnit *unit = health_unit(j, kind);
        const char *result = unit ? health_method(j, unit, name) : NULL;
        if (result) {
          *bounded = unit == previous_reading && !strcmp(name, unit->getter);
          kind = result;
          continue;
        }
      }
      if (instance && j->sparse && token_is(&j->l, "(")) {
        const SparseArrayType *array = sparse_array(j, kind);
        const char *result = array ? sparse_member(j, array, kind, name) : NULL;
        if (result) {
          kind = result;
          continue;
        }
      }
      if (instance && j->rs_packer && rs_packer(j, kind) && token_is(&j->l, "(")) {
        const char *result = rs_packer_member(j, name);
        if (result) {
          kind = result;
          continue;
        }
      }
      if (instance && j->rs_matrices && token_is(&j->l, "(")) {
        int matrix = rs_matrix(j, kind);
        const char *result = matrix ? rs_matrix_member(j, matrix, name) : NULL;
        if (result) {
          kind = result;
          continue;
        }
      }
      if (instance && j->rs_vectors) {
        const char *component = rs_component_type(j, kind, name);
        if (component) {
          write_word(j, format(j, ".%s", name));
          kind = component;
          continue;
        }
      }
      if (instance && j->hex_format && !strcmp(kind, "java.util.HexFormat") &&
          token_is(&j->l, "(")) {
        kind = hex_format_method(j, name);
        continue;
      }
      if (instance && j->futures && future_type(kind) && token_is(&j->l, "(")) {
        kind = future_method(j, kind, name);
        continue;
      }
      if (instance && j->functions && function_type(kind) && token_is(&j->l, "(")) {
        const JavaFn *fn = function_type(kind);
        const char *order = comparator_kind(kind)
                                ? comparator_method(j, primary_start, kind, name)
                                : NULL;
        if (order) {
          kind = order;
          continue;
        }
        const char *joined = joined_function(j, kind, fn, name);
        if (joined) {
          kind = joined;
          continue;
        }
        write_word(j, format(j, ".%s", name));
        if (!strcmp(name, fn->method)) {
          function_arguments(j, kind);
          kind = fn_arg(j, kind, fn->result);
        } else {
          arguments(j);
        }
        continue;
      }
      if (instance && j->maps && token_is(&j->l, "(") &&
          (!strcmp(kind, "java.util.concurrent.ConcurrentHashMap") ||
           !strcmp(kind, "java.util.concurrent.ConcurrentHashMap<string,string>"))) {
        const char *result = concurrent_bulk_method(j, name);
        if (result) {
          kind = result;
          continue;
        }
      }
      if (instance && j->maps && !strcmp(name, "spliterator") &&
          !strncmp(kind, "java.util.", 10) && token_is(&j->l, "(")) {
        const char *storage = collection_type(kind);
        if (storage && !strcmp(storage, "$StringSet")) {
          expect(j, "(");
          expect(j, ")");
          j->pipelines = 1;
          wrap(j, primary_start, "$setSplit(", ")");
          kind = "$SplitCursor";
          continue;
        }
      }
      if (instance && j->pipelines && pipeline_kind(kind) && token_is(&j->l, "(")) {
        kind = pipeline_method(j, kind, name);
        continue;
      }
      if (instance && !strcmp(kind, "$jdkLocale") && token_is(&j->l, "(")) {
        j->locales = 1;
      }
      const char *answer = instance ? class_answer(kind, name) : NULL;
      if (answer && token_is(&j->l, "(")) {
        kind = ask_class(j, primary_start, kind, name, answer);
        continue;
      }
      if (!strcmp(name, "this") && j->descriptor->outer &&
          !strcmp(kind, j->descriptor->outer->name)) {
        j->length = primary_start;
        write_word(j, "this.$outer");
        continue;
      }
      if (!strcmp(name, "new")) {
        Name *enclosing = lookup(j->declared_types, kind);
        const char *simple = identifier(j);
        Name *part = enclosing ? lookup(enclosing->nested, simple) : NULL;
        if (!part || part->is_static) {
          error(j, "expected an inner class");
        }
        kind = part->type;
        wrap(j, primary_start, format(j, "new %s(", kind), "");
        expect(j, "(");
        if (!token_is(&j->l, ")")) {
          do {
            write_word(j, ",");
            expression(j, NULL);
          } while (take(j, ","));
        }
        expect(j, ")");
        write_word(j, ")");
        continue;
      }
      if (instance && monitor_member(j, primary_start, name)) {
        kind = "void";
        continue;
      }
      kind = instance ? bound_with(j, kind, name) : kind;
      if ((!strcmp(kind, "$jdkBoxFloat") || !strcmp(kind, "$jdkBoxInt") ||
           number_class(j, kind)) &&
          strlen(name) > 5 && !strcmp(name + strlen(name) - 5, "Value") &&
          take(j, "(")) {
        expect(j, ")");
        if (number_class(j, kind)) {
          j->boxes |= 1;
          wrap(j, primary_start, "$asNumber(", ")");
        }
        write_word(j, format(j, ".%s()", name));
        kind = piece(j, name, strlen(name) - 5);
        continue;
      }
      if (instance && token_is(&j->l, "(") &&
          (xml_transform_string_method(kind, name) ||
           (logging_type(kind) &&
            (!strcmp(name, "getHead") || !strcmp(name, "getTail") ||
             !strcmp(name, "format") || !strcmp(name, "formatMessage") ||
             !strcmp(name, "getMessage") || !strcmp(name, "getName"))))) {
        write_word(j, format(j, ".%s", name));
        arguments(j);
        kind = "String";
        continue;
      }
      /* LayoutManager2 alignment returns float. Preserve it for binary
       * numeric promotion even when the receiver was declared using var. */
      if (instance && token_is(&j->l, "(") &&
          (!strcmp(kind, "javax.swing.BoxLayout") ||
           !strcmp(kind, "javax.swing.OverlayLayout") ||
           !strcmp(kind, "java.awt.LayoutManager2")) &&
          (!strcmp(name, "getLayoutAlignmentX") ||
           !strcmp(name, "getLayoutAlignmentY"))) {
        write_word(j, format(j, ".%s", name));
        arguments(j);
        kind = "float";
        continue;
      }
      if (instance && token_is(&j->l, "(") && image_param_type(kind) &&
          (!strcmp(name, "getCompressionTypes") ||
           !strcmp(name, "getCompressionQualityDescriptions"))) {
        write_word(j, format(j, ".%s", name));
        arguments(j);
        kind = "String[]";
        continue;
      }
      if (instance && image_stream_type(kind) && !strcmp(name, "readFully") &&
          take(j, "(")) {
        write_word(j, ".readFully(");
        const char *array = operation(j, 2);
        if (take(j, ",")) {
          write_word(j, ",");
          expression(j, "int");
          expect(j, ",");
          write_word(j, ",");
          expression(j, "int");
          const char *types[] = {"byte[]", "char[]",  "short[]",  "int[]",
                                 "long[]", "float[]", "double[]", NULL};
          int k = 0;
          while (types[k] && strcmp(types[k], array)) {
            k++;
          }
          if (!types[k]) {
            error(j, "expected primitive array for ImageIO readFully");
          }
          write_word(j, format(j, ",%d", k));
        } else if (strcmp(array, "byte[]")) {
          error(j, "expected byte array for ImageIO readFully");
        }
        expect(j, ")");
        write_word(j, ")");
        kind = "void";
        continue;
      }
      if (instance && image_stream_type(kind) &&
          (!strcmp(name, "toString") || !strcmp(name, "readUTF") ||
           !strcmp(name, "readLine")) &&
          token_is(&j->l, "(")) {
        write_word(j, format(j, ".%s", name));
        arguments(j);
        kind = "String";
        continue;
      }
      if (instance && token_is(&j->l, "(") &&
          (builder_type(j, kind) ||
           (!strcmp(name, "append") && !strcmp(kind, "Appendable") &&
            !lookup(j->declared_types, kind)))) {
        if (!strcmp(kind, "Appendable")) {
          wrap(j, primary_start, "$append(", "");
        }
        kind = builder_method(j, kind, name);
        continue;
      }
      /* Java String and CharSequence expose UTF-16 units. The shared string
       * core supplies storage; these bounds and dispatch rules are Java's. */
      int string = !strcmp(kind, "String") && !lookup(j->declared_types, kind);
      int sequence = !strcmp(kind, "CharSequence") && !lookup(j->declared_types, kind);
      if (instance && (string || sequence) && token_is(&j->l, "(")) {
        const char *result = java_text_method(j, primary_start, name, sequence);
        if (result) {
          kind = result;
          continue;
        }
      }
      if (instance && (string || sequence) && !strcmp(name, "length") && take(j, "(")) {
        expect(j, ")");
        if (sequence) {
          wrap(j, primary_start,
               "((value: any) => typeof value === 'string' ? "
               "value.length : value.length())(",
               ")");
          j->char_sequences = 1;
        } else {
          write_word(j, ".length");
        }
        kind = "int";
        continue;
      }
      if (instance && (string || sequence) && !strcmp(name, "charAt") && take(j, "(")) {
        wrap(j, primary_start,
             sequence ? "((value: $JavaCharSequence, index: number) => "
                        "typeof value !== 'string' ? value.charAt(index) : "
                        "$charAt(value, index))("
                      : "$charAt(",
             "");
        j->chars = 1;
        write_word(j, ",");
        expression(j, "int");
        expect(j, ")");
        write_word(j, ")");
        if (sequence) {
          j->char_sequences = 1;
        }
        kind = "char";
        continue;
      }
      if (instance && (string || sequence) && !strcmp(name, "toString") &&
          take(j, "(")) {
        expect(j, ")");
        wrap(j, primary_start,
             "((value: any) => typeof value === 'string' ? "
             "value : value.toString())(",
             ")");
        j->char_sequences = 1;
        kind = "String";
        continue;
      }
      if (instance && (string || sequence) && !strcmp(name, "subSequence") &&
          take(j, "(")) {
        wrap(j, primary_start,
             "((value: $JavaCharSequence, start: number, end: number): "
             "$JavaCharSequence => { "
             "if (typeof value !== 'string') return value.subSequence(start, end); "
             "if (start < 0 || end < start || end > value.length) throw new "
             "Error('StringIndexOutOfBoundsException: Range ['+start+', '+end+"
             "') out of bounds for length '+value.length); "
             "return value.substring(start, end); })(",
             "");
        write_word(j, ",");
        expression(j, "int");
        expect(j, ",");
        write_word(j, ",");
        expression(j, "int");
        expect(j, ")");
        write_word(j, ")");
        j->char_sequences = 1;
        kind = "CharSequence";
        continue;
      }
      if (instance && strchr(kind, '[') && !strcmp(name, "clone") && take(j, "(")) {
        expect(j, ")");
        write_word(j, ".slice()");
        continue;
      }
      const char *typed = instance ? boxed_member(j, primary_start, kind, name) : NULL;
      if (instance && !typed && token_is(&j->l, "(") && error_kind(j, kind)) {
        typed = caught_member(j, primary_start, name);
      }
      if (instance && !typed) {
        typed = comparable_member(j, primary_start, kind, name);
        typed = typed ? typed : object_member(j, primary_start, kind, name);
      }
      if (instance && !typed && token_is(&j->l, "(")) {
        typed = loop_method(j, primary_start, kind, name);
      }
      if (!instance && !typed) {
        inherited_static(j, primary_start, kind, name);
      }
      j->library_member = j->variable_result = j->lambda_result = 0;
      typed = typed ? typed : member_access(j, kind, name);
      if (typed) {
        library_result(j, primary_start, typed);
        kind = typed;
        continue;
      }
      Name *slot = bound_member(bound_type(j, kind), name, token_is(&j->l, "("));
      if (slot) {
        write_word(j, ".");
        if (slot->signature) {
          kind = member_call(j, slot, 1);
        } else {
          write_word(j, slot->overload);
          kind = slot->type;
        }
        continue;
      }
      const char *made = stream_method(j, kind, name);
      if (made) {
        write_word(j, format(j, ".%s", name));
        arguments(j);
        kind = made;
        const char *entry = stream_entry(j, kind);
        if (entry) { /* The helper can have a stream of a library. */
          wrap(j, primary_start, entry, ")");
        }
        continue;
      }
      j->outside_call = token_is(&j->l, "(") && lookup(j->outside_types, kind);
      Name *owner = reified_declaration(j, kind);
      if (j->descriptor && j->descriptor->synth_painter && !strcmp(kind, "super")) {
        owner = lookup(j->declared_types, j->descriptor->base);
      }
      Name *owned = !strcmp(kind, j->owner) ? j->members
                    : owner                 ? owner->members
                                            : NULL;
      Name *field = named_member(owned, name, token_is(&j->l, "("));
      kind = !strcmp(kind, "$Lanes") && instance && !strcmp(name, "toDoubleArray") &&
                     token_is(&j->l, "(")
                 ? "double[]"
             : field                                        ? field->type
             : strchr(kind, '[') && !strcmp(name, "length") ? "int"
                                                            : "";
      write_word(j, ".");
      if (field && field->overload) {
        kind = member_call(j, field, 0);
      } else {
        write_word(j, property(field, name, token_is(&j->l, "(")));
      }
    } else {
      if (token_is(&j->l, "++") || token_is(&j->l, "--")) {
        const Element *changed = changed_element(j);
        if (*kind) {
          step_place(j, primary_start, changed, kind, j->l.token.text, 0);
        } else {
          write_word(j, j->l.token.text);
        }
        next(j);
      }
      return kind;
    }
  }
}

/* Source classes are constructed as ZX records. A qualified marker is
 * inherited with the base record and cannot collide with a Java identifier.
 * The tested expression must run exactly once, including for null. */
static const char *class_marker(Java *j, const char *name, int declaration) {
  Name *import = declaration ? NULL : reified_declaration(j, name);
  Name *local = declaration ? j->descriptor : import;
  const char *package = awt_callback_type(name) ? NULL : j->package;
  Name *class = declaration ? NULL : class_of(j, name);
  if (class && class->home) {
    package = class->home->package;
    name = class->name;
  } else if (import && import->type) {
    package = NULL;
    name = import->type + (*import->type == '$');
  } else if (local && local->binary) {
    name = local->binary;
  }
  size_t length = strlen(name) + (package ? strlen(package) : 0) + 20;
  char *marker = source_alloc(j->l.source->arena, length);
  snprintf(marker, length, "\"[[java:%s%s%s]]\"", package ? package : "",
           package ? "." : "", name);
  return marker;
}

/* Every interface that a class has, including those of its interfaces, which the source
 * FROM names. WRITTEN are the markers that the class has already. */
static void list_markers(Java *j, Java *from, Name *interfaces, Name **all,
                         unsigned depth) {
  for (Name *i = interfaces; i && depth < 60; i = i->next) {
    const char *name = piece(j, i->name, strcspn(i->name, "<"));
    const char *marker = class_marker(from, name, 0);
    if (!lookup(*all, marker)) {
      declare(j, all, marker, NULL, 0);
    }
    Name *class = class_of(from, name);
    if (class && !class->prefix) {
      list_markers(j, class->home ? class->home : from, class->interfaces, all,
                   depth + 1);
    }
  }
}

/* Writes those as fields. */
static void interface_markers(Java *j, Java *from, Name *interfaces, Name **written) {
  Name *before = *written;
  list_markers(j, from, interfaces, written, 0);
  for (Name *each = *written; each != before; each = each->next) {
    write_word(j, format(j, "%s= true;", each->name));
  }
}

/* The markers of the interface KIND and of those that it extends, for its lambda. */
static void lambda_markers(Java *j, const char *kind) {
  Name *class = class_of(j, kind), *all = NULL;
  Java *from = class && class->home ? class->home : j;
  if (!class || class->prefix || !class->is_interface) {
    return;
  }
  declare(j, &all, class_marker(j, piece(j, kind, strcspn(kind, "<")), 0), NULL, 0);
  list_markers(j, from, class->interfaces, &all, 0);
  for (Name *each = all; each; each = each->next) {
    write_word(j, format(j, "%s:true,", each->name));
  }
}

/* Use the common parser's precedence. Java promotes narrow integer operands
 * to int and rounds a numeric result before its enclosing operation. */
/* The shared type syntax has already normalized String and boxed Integer.
 * Substitute the actual argument of a single-parameter source declaration. */
static const char *substitute(Java *j, Name *descriptor, const char *target,
                              const char *parameter) {
  if (!parameter || !descriptor->parameters || descriptor->parameters->next ||
      strcmp(parameter, descriptor->parameters->name)) {
    return parameter;
  }
  const char *open = strchr(target, '<');
  if (!open) {
    return descriptor->parameters->type ? descriptor->parameters->type : "Object";
  }
  const char *actual =
      source_text(j->l.source->arena, open + 1, strcspn(open + 1, ">"));
  if (!strcmp(actual, "$JavaException")) {
    return "Exception";
  }
  if (!strcmp(actual, "$JavaRuntimeException")) {
    return "RuntimeException";
  }
  return java_argument(j, actual);
}

static Name *functional_method(Java *j, const char *target) {
  const JavaFn *fn = function_type(target);
  if (fn) {
    return fn_descriptor(j, target, fn);
  }
  const char *raw = source_text(j->l.source->arena, target, strcspn(target, "<"));
  Name *descriptor = lookup(j->declared_types, raw);
  fn = descriptor ? function_type(descriptor->type) : NULL;
  if (fn) {
    return fn_descriptor(j, target, fn);
  }
  if (!descriptor || !descriptor->functional || !descriptor->functional->thrown) {
    Name *single = interface_method(j, target);
    if (single) {
      return single;
    }
  }
  if (!descriptor || !descriptor->functional) {
    Name *listener = lookup(j->android_types, target);
    const char *slot = listener ? callback_record(j, 'L', listener->type) : NULL;
    if (slot) {
      /* Inferred parameters need not be imported by the caller. Keep the
       * canonical name for Java lookup and emit its SDK storage directly. */
      Name *method = NULL;
      declare(j, &method, slot, "void", 0);
      method->arity = 1;
      method->parameter = next_field(slot);
      declare(j, &method->arguments, "", method->parameter, 0);
      return method;
    }
    return NULL;
  }
  Name *method = source_alloc(j->l.source->arena, sizeof *method);
  *method = *descriptor->functional;
  method->parameter = substitute(j, descriptor, target, method->parameter);
  Name **tail = &method->arguments;
  for (Name *arg = descriptor->functional->arguments; arg; arg = arg->next) {
    Name *copy = source_alloc(j->l.source->arena, sizeof *copy);
    *copy = *arg;
    copy->type = substitute(j, descriptor, target, arg->type);
    copy->next = NULL;
    *tail = copy;
    tail = &copy->next;
  }
  method->type = substitute(j, descriptor, target, method->type);
  method->thrown = substitute(j, descriptor, target, method->thrown);
  return method;
}

static const char *pattern_part(Java *j, const char *value, const char *from);

/* The components of a record pattern, whose opening parenthesis has been read, as
 * statements that set the variables or return false. TARGET is the type of VALUE. */
static const char *component_patterns(Java *j, const char *from, const char *tested,
                                      const char *value) {
  size_t raw = strcspn(tested, "<");
  Name *record = class_of(j, tested);
  if (!record || !record->is_record) {
    error(j, "expected a record pattern");
  }
  const char *target =
      !tested[raw] && !strncmp(from, tested, raw) && from[raw] == '<' ? from : tested;
  const char *name = format(j, "$record%u", ++j->serial);
  const char *out =
      format(j, "const %s = %s as %s;", name, value, mapped_type(j, target));
  for (Name *c = record->components; c; c = c->next) {
    out = format(j, "%s%s", out,
                 pattern_part(j, format(j, "%s.%s()", name, c->name),
                              substitute(j, record, target, c->type)));
    if (c->next) {
      expect(j, ",");
    }
  }
  expect(j, ")");
  return out;
}

/* One pattern for VALUE, an expression of type FROM. */
static const char *pattern_part(Java *j, const char *value, const char *from) {
  if (token_is(&j->l, "_") && (after(j, ",") || after(j, ")"))) {
    next(j);
    return "";
  }
  take(j, "final");
  int any = take(j, "var");
  const char *kind = any ? from : type(j);
  int test = strcmp(kind, from) && !plain_kind(kind);
  const char *part = format(j, "$part%u", ++j->serial);
  const char *out = format(j, "const %s: any = %s;", part, value);
  if (test || token_is(&j->l, "(")) {
    out = format(j, "%sif (!((value: unknown): boolean => %s)(%s)) return false;", out,
                 type_test(j, piece(j, kind, strcspn(kind, "<"))), part);
  }
  if (take(j, "(")) {
    return format(j, "%s%s", out, component_patterns(j, from, kind, part));
  }
  const char *binding = identifier(j);
  if (!strcmp(binding, "_")) {
    return out;
  }
  declare(j, &j->patterns, binding, kind, 0);
  declare(j, &j->locals, binding, kind, 0);
  return format(j, "%s%s = %s;", out, binding,
                test ? pattern_value(j, kind, part) : part);
}

static const char *record_pattern(Java *j, const char *left, const char *tested,
                                  const char *test) {
  return format(j,
                "((value: unknown) => { if (!(%s)) return false; %s return true; })(",
                test, component_patterns(j, left, tested, "value"));
}

/* A null that is a whole branch takes the type of the other branch. */
static int typed_null(Java *j, const char *kind) {
  size_t length = strlen(kind);
  return class_of(j, kind) || unboxed_kind(j, kind) || !strcmp(kind, "String") ||
         type_variable(j, kind) || (length > 2 && !strcmp(kind + length - 2, "[]")) ||
         !strcmp(kind, "StringBuilder");
}

static int null_branch(Java *j) {
  if (!token_is(&j->l, "null") ||
      !(after(j, ":") || after(j, ";") || after(j, ")") || after(j, ","))) {
    return 0;
  }
  write_word(j, "(null as any)");
  next(j);
  return 1;
}

#include "branches.h"

static const char unit_support[] =
    "const $charAt=(s:string,i:number):number=>{if(!(i>=0&&i<s.length))throw new "
    "Error('StringIndexOutOfBoundsException: Index '+i+"
    "' out of bounds for length '+s.length);return s.charCodeAt(i);}; ";

static const char divisor_support[] =
    "const $noDivisor=():never=>{throw new Error('ArithmeticException');}; ";

static void check_divisor(Java *j, size_t start) {
  const char *value = trimmed(j, start, j->length);
  size_t digits = strspn(value, "0123456789");
  if (digits && !value[digits] && strspn(value, "0") < digits) {
    return;
  }
  j->divides = 1;
  wrap(j, start, "(",
       digits && !value[digits] ? " as number || $noDivisor())" : " || $noDivisor())");
}

static int end_place(Java *j, Place place) {
  if (*place.after) {
    write_word(j, place.after);
  }
  return 1;
}

/* x op= y converts its result to the type of x, as x = (T)(x op y) does. */
static int compound_assignment(Java *j, size_t start, const char *kind,
                               const Element *element) {
  const char *op = j->l.token.text, *boxed = unboxed_kind(j, kind), *written = kind;
  kind = boxed ? boxed : kind;
  int text = !strcmp(kind, "String") && !strcmp(op, "+=");
  int narrow = integral(kind), single = !strcmp(kind, "float");
  int boolean = !strcmp(kind, "boolean"),
      wide = !strcmp(kind, "long") && (big_longs(j) || (*op != '+' && *op != '-'));
  if (!text && !element && !narrow && !single && !boolean && !wide && !boxed) {
    return 0;
  }
  Place place = place_of(j, element, trimmed(j, start, j->length), written);
  const char *target = place.read;
  const char *simple = piece(j, op, strlen(op) - 1);
  j->length = start;
  write_word(j, place.before);
  write_word(j, place.write);
  write_word(j, text && !element ? "+=" : "=");
  if (text && element) {
    write_word(j, place.read);
    write_word(j, "+");
  }
  next(j);
  size_t result = j->length;
  if (!text) {
    size_t at = j->length;
    write_word(j, target);
    if (boxed) {
      unbox(j, at, written);
    }
  }
  size_t operator_at = j->length;
  if (!text) {
    write_word(j, simple);
  }
  size_t value = j->length, first = j->l.token.start;
  const char *given = operation(j, 2);
  if (!text && holds_box(j, given)) {
    given = unbox(j, value, given);
  }
  /* The value can be x ? y : z, which binds weaker than the operator does. */
  if (!text && j->last.start != first) {
    wrap(j, value, "(", ")");
  }
  if (text) {
    if (!number_text(j, value, given) && !literal_text(j, value)) {
      wrap(j, value, "\"\"+(", ")");
    }
    return end_place(j, place);
  }
  if (boolean) {
    wrap(j, value, "Number(", ")");
    wrap(j, result, "((Number(", "");
    j->length--; /* Close the first operand where the operator starts. */
    wrap(j, operator_at + strlen("((Number("), ")", "");
    write_word(j, ") !== 0)");
    return end_place(j, place);
  }
  if (!*given) {
    given = strchr("*/%+-", *simple) ? "double" : "int";
  }
  int integer = integral(given) || !strcmp(given, "long"),
      big = (wide || !strcmp(given, "long")) && big_longs(j);
  if (big && narrow) {
    long_operation(j, result, operator_at, simple, "long", given);
    convert(j, result, kind, "long");
  } else if (big && !integer) {
    long_part_double(j, result, operator_at);
    wrap(j, result, "$toLong(", ")");
    j->longs = 1;
  } else if (narrow && integer) {
    if (*simple == '/' || *simple == '%') {
      check_divisor(j, value);
    }
    if (*simple == '*') {
      j->buffer[operator_at] = ',';
      j->numeric |= 4;
      wrap(j, result, "$javaMul32(", ")");
    }
    convert(j, result, kind, "int");
  } else if (wide && integer) {
    long_operation(j, result, operator_at, simple, "long", given);
  } else if (wide) {
    wrap(j, result, "Math.trunc(", ")");
  } else {
    if (big) {
      wrap(j, value, "Number(", ")");
    }
    convert(j, result, kind, "double");
  }
  if (boxed && object_kind(j, written)) {
    convert(j, result, written, kind);
  }
  return end_place(j, place);
}

static const char *operation_with_range(Java *j, int minimum, int *bounded) {
  if (++j->depth > 160) {
    error(j, "expression nesting too deep");
  }
  size_t start = j->length;
  Lexer begin = j->l;
  Name *array = NULL;
  if (j->l.token.kind == TOK_NAME && after(j, "[")) {
    array = lookup(j->locals, j->l.token.text);
  }
  const char *left = operand(j, bounded);
  const Element *element = changes_element(j) ? changed_element(j) : NULL;
  const Name *stored = array ? class_of(j, left) : NULL;
  int checked = array && strchr(array->type, '[') && token_is(&j->l, "=") &&
                !strcmp(j->last.text, "]") && !integral(left) && strcmp(left, "long") &&
                strcmp(left, "double") && strcmp(left, "float") &&
                strcmp(left, "boolean") && !unboxed_kind(j, left) &&
                !strchr(left, '.') && strcmp(left, "String") &&
                !(stored && (stored->is_final || stored->is_enum || stored->is_record));
  for (;;) {
    const char *op = j->l.token.text;
    int level = j->l.token.kind == TOK_OPERATOR || token_is(&j->l, "instanceof")
                    ? parse_precedence(op)
                    : 0;
    if (level < minimum) {
      break;
    }
    *bounded = 0;
    if (take(j, "instanceof")) {
      const char *tested = type(j);
      const char *test = type_test(j, tested);
      const char *prefix = format(j, "((value: unknown) => %s)(", test);
      if (take(j, "(")) {
        prefix = record_pattern(j, left, tested, test);
      } else if (j->l.token.kind == TOK_NAME) {
        const char *binding = identifier(j);
        declare(j, &j->patterns, binding, tested, 0);
        declare(j, &j->locals, binding, tested, 0);
        prefix = format(j,
                        "((value: unknown) => { if (!(%s)) return false; %s = %s; "
                        "return true; })(",
                        test, binding, pattern_value(j, tested, "value"));
      }
      wrap(j, start, prefix, ")");
      left = "boolean";
      continue;
    }
    if (take(j, "?")) {
      write_word(j, "?");
      size_t first = j->length;
      const char *yes = null_branch(j) ? "null" : operation(j, 2);
      size_t middle = j->length;
      expect(j, ":");
      write_word(j, ":");
      size_t second = j->length;
      const char *no = null_branch(j) ? "null" : operation(j, 3);
      Arm other = {second, j->length, no, NULL}, one = {first, middle, yes, &other};
      left = settle_arms(j, &one);
      continue;
    }
    if (level == 2 && strcmp(op, "=") && compound_assignment(j, start, left, element)) {
      continue;
    }
    size_t operator_at = j->length;
    write_word(j, !strcmp(op, "==") ? "===" : !strcmp(op, "!=") ? "!==" : op);
    next(j);
    size_t rhs = j->length;
    size_t rhs_token = j->l.token.start;
    int nonzero_literal = j->l.token.kind == TOK_NUMBER && j->l.token.number > 0 &&
                          j->l.token.number <= 2147483647;
    const char *right;
    if (level == 2 && !checked && *left && !numeric_rank(left) &&
        token_is(&j->l, "null") && (after(j, ";") || after(j, ")"))) {
      write_word(j, "(null as any)");
      next(j);
      right = left;
    } else if (checked && token_is(&j->l, "null") &&
               (after(j, ";") || after(j, ")") || after(j, ","))) {
      /* A null store has the same component type as a null initializer. */
      default_value(j, left);
      next(j);
      right = left;
    } else if (level == 2 && !strcmp(op, "=") && functional_method(j, left) &&
               lambda_parameters(j) != LAMBDA_NONE) {
      expression(j, left);
      right = left;
    } else {
      const char *expected = j->expected;
      j->expected = level == 2 && !strcmp(op, "=") && *left ? left : expected;
      right = operation(j, level == 2 ? level : level + 1);
      j->expected = expected;
    }
    if (level == 2 && strcmp(op, "=") && holds_box(j, right)) {
      right = unbox(j, rhs, right);
    }
    if (level != 2 && (holds_box(j, left) || holds_box(j, right)) &&
        !(!strcmp(op, "+") && (!strcmp(left, "String") || !strcmp(right, "String"))) &&
        (level != 9 || plain_kind(left) || plain_kind(right))) {
      if (holds_box(j, right)) {
        right = unbox(j, rhs, right);
      }
      if (holds_box(j, left)) {
        size_t added = unbox_part(j, start, operator_at, left);
        operator_at += added;
        rhs += added;
        const char *object = box_object(j, left);
        left = unboxed_kind(j, object ? object : left);
      }
    }
    if ((!strcmp(left, "long") || !strcmp(right, "long")) && big_longs(j)) {
      if (!strcmp(right, "long") &&
          (floating(left) || (integral(left) && level == 11))) {
        convert(j, rhs, floating(left) ? "double" : "int", right);
      } else if (floating(right) && level != 2) {
        size_t added = long_part_double(j, start, operator_at);
        operator_at += added;
        rhs += added;
      }
    }
    if (level == 2) {
      if (!strcmp(op, "=")) {
        convert(j, rhs, left,
                !strcmp(right, "long") && floating(left) ? "double" : right);
        if (j->field_end == operator_at && shipped_kind(j, left)) {
          /* Any object with the methods will do. */
          wrap(j, rhs, "(", " as any)");
        }
        if (checked) {
          class_object(j, array->type);
        }
        if (element) {
          const char *value = trimmed(j, rhs, j->length);
          j->length = start;
          write_word(
              j, element_store(j, element, value, checked ? "$checkedStore" : NULL));
          element = NULL;
        }
      }
    } else if (level == 4 || level == 5 || level == 9 || level == 10) {
      left = "boolean";
    } else if (level >= 6 && level <= 8 && !strcmp(left, "boolean") &&
               !strcmp(right, "boolean")) {
      /* Eager boolean operators must evaluate both operands, in order. */
      wrap(j, rhs, "Number(", ")");
      j->buffer[operator_at] = ')';
      j->buffer[operator_at + 1] = *op;
      wrap(j, start, "((Number(", ") !== 0)");
    } else if (level != 9 && level != 10 && level > 5 &&
               long_operation(j, start, operator_at, op, left, right)) {
      left = "long";
    } else if (level == 11 || (integral(left) && integral(right))) {
      if ((!strcmp(op, "/") || !strcmp(op, "%")) &&
          !(nonzero_literal && j->last.start == rhs_token)) {
        check_divisor(j, rhs);
      }
      if (!strcmp(op, "*")) {
        j->buffer[operator_at] = ',';
        j->numeric |= 4;
        wrap(j, start, "$javaMul32(", ")");
      } else if (level >= 12 || !strcmp(op, ">>>")) {
        wrap(j, start, "((", ") | 0)");
      }
      left = "int";
    } else if (!strcmp(op, "+") &&
               (!strcmp(left, "String") || !strcmp(right, "String"))) {
      if (!number_text(j, rhs, right)) {
        if (text_function(j, left)) {
          wrap(j, operator_at, ")", "");
          wrap(j, start, text_function(j, left), "");
        } else if (!literal_text(j, start) && !literal_text(j, rhs)) {
          /* A String that is null is no text in the output. */
          wrap(j, start, "\"\"+", "");
        }
      }
      left = "String";
    } else if ((!strcmp(op, "+") || !strcmp(op, "-")) &&
               ((!strcmp(left, "long") &&
                 (integral(right) || !strcmp(right, "long"))) ||
                (integral(left) && !strcmp(right, "long")))) {
      /* Retain binary numeric promotion for overloaded calls such as addI64. */
      left = "long";
    } else if (*left && *right &&
               (!strcmp(left, "double") || !strcmp(right, "double"))) {
      left = "double";
    } else if (*left && *right && (!strcmp(left, "float") || !strcmp(right, "float"))) {
      j->numeric |= 1;
      wrap(j, start, "$javaF32(", ")");
      left = "float";
    } else {
      left = "";
    }
  }
  j->depth--;
  return left;
}

static void functional_annotation(Java *j, const char *type) {
  const char *storage =
      !strncmp(type, "android.", 8) ? callback_record(j, 'R', type) : NULL;
  if (storage) {
    write_word(j, format(j, ":%s", storage));
  } else {
    annotation(j, type);
  }
}

static void expression(Java *j, const char *target) {
  int open = j->open_lambda;
  Lexer look = j->l;
  int parenthesized = token_take(&look, "(");
  if (parenthesized) {
    unsigned depth = 1;
    while (depth && look.token.kind != TOK_END) {
      if (token_is(&look, "(")) {
        depth++;
      }
      if (token_is(&look, ")")) {
        depth--;
      }
      lex_next(&look);
    }
    parenthesized = !depth && token_is(&look, "->");
  }
  if (target && type_reference(j, target)) {
    return;
  }
  j->open_lambda = 0;
  if (target && (parenthesized || (j->l.token.kind == TOK_NAME && after(j, "->")))) {
    Name *method = functional_method(j, target);
    if (!method) {
      error(j, "expected a single-method interface declared in this source");
    }
    const char *given = open ? open_result : method->type;
    Name *scope = j->locals;
    size_t lambda = j->l.token.start;
    if (parenthesized) {
      expect(j, "(");
    }
    int library = function_type(target) != NULL;
    const char *last = ")"; /* What ends the lambda. */
    const char *awt = library ? awt_callback_type(target) : NULL;
    if (awt) {
      j->awt_multicast = 1;
      write_word(j,
                 format(j, "({%s:true,%s:(", class_marker(j, target, 0), method->name));
    } else if (library) {
      const char *known =
          tests_functions(j)
              ? tested_function(j, piece(j, target, strcspn(target, "<")))
              : NULL;
      j->functions |= known ? 3 : 1;
      last = known ? format(j, ",'%s')", known) : last;
      write_word(j, known ? "new $KnownFn((" : "new $JavaFn((");
    } else {
      write_word(j, "({");
      lambda_markers(j, target);
      lambda_defaults(j, target);
      write_word(j, method->name);
      write_word(j, ": (");
    }
    Name *argument = method->arguments;
    int count = 0;
    if (!parenthesized || !token_is(&j->l, ")")) {
      do {
        if (!argument) {
          error(j, "lambda parameter count mismatch");
        }
        Lexer look = j->l;
        lex_next(&look);
        const char *parameter;
        if (j->l.token.kind == TOK_NAME &&
            (token_is(&look, ",") || token_is(&look, ")") || token_is(&look, "->"))) {
          parameter = identifier(j);
        } else {
          take(j, "final");
          const char *declared = type(j);
          if (strcmp(dispatch_type(j, declared), dispatch_type(j, argument->type))) {
            error(j, "lambda parameter type mismatch");
          }
          parameter = identifier(j);
        }
        if (lookup(j->locals, parameter) != lookup(scope, parameter)) {
          error(j, "duplicate lambda parameter");
        }
        if (count++) {
          write_word(j, ",");
        }
        write_word(j, declare_local(j, parameter, argument->type));
        /* Erased reference parameters accept null, including the absent
         * value supplied to Map.compute. Keep the Java type in locals. */
        functional_annotation(
            j, library && !strcmp(argument->type, "String") ? "any" : argument->type);
        argument = argument->next;
      } while (parenthesized && take(j, ","));
    }
    if (argument) {
      error(j, "missing lambda parameter");
    }
    if (parenthesized) {
      expect(j, ")");
    }
    expect(j, "->");
    write_word(j, ")");
    if (token_is(&j->l, "{")) {
      annotation(j, method->type);
    }
    write_word(j, "=>");
    if (token_is(&j->l, "{")) {
      const char *result = j->result, *thrown = j->lambda_throws;
      const char *returned = j->returned;
      j->returned = NULL;
      j->result = given;
      j->lambda_throws = method->thrown ? method->thrown : "";
      block(j);
      j->lambda_throws = thrown;
      j->result = result;
      j->written = j->returned;
      j->returned = returned;
    } else {
      expression(j, given);
    }
    write_word(j, library && !awt ? last : "})");
    j->locals = scope;
    record_frame(
        j, lambda,
        format(j, "lambda$%s$%d", j->method ? j->method : "new", j->lambdas++));
    return;
  }
  if (target && strchr(target, '[') && token_is(&j->l, "{")) {
    array_initializer(j, source_text(j->l.source->arena, target, strlen(target) - 2));
    return;
  }
  size_t start = j->length;
  const char *expected = j->expected;
  j->expected = target;
  j->whole = j->l.token.start + 1;
  const char *from = operation(j, 2);
  j->expected = expected;
  if (target && token_is(&j->l, ":") && after(j, ":")) {
    j->open_lambda = open;
    value_reference(j, target, from, start);
    return;
  }
  if (target && !strcmp(target, "var") &&
      (!strcmp(from, "Object") || bound_type(j, from) || class_of(j, from) ||
       integral(from) || !strcmp(from, "boolean") || from[strcspn(from, "[")] ||
       !strcmp(from, "char") || !strcmp(from, "byte") || !strcmp(from, "short") ||
       !strcmp(from, "char[]") || !strcmp(from, "byte[]") || !strcmp(from, "short[]") ||
       !strcmp(from, "$Lanes") || !strcmp(from, "double[]") ||
       !strcmp(from, "double") || !strcmp(from, "float") || !strcmp(from, "long") ||
       builder_type(j, from) || !strcmp(from, "java.util.HexFormat") ||
       swing_type(j, from) || !strcmp(from, "String") || future_type(from) ||
       xml_transform_type(from) || logging_type(from) || naming_type(from) ||
       midi_type(from) || image_stream_type(from) || image_param_type(from) ||
       serial_type(from) || locale_type(from) || scan_type(from) ||
       text_format_type(from) || throwable_type(from) || util_error_arity(from) >= 0 ||
       pipeline_kind(from) || (j->maps && collection_type(from))) &&
      j->locals) {
    j->locals->type = from;
  }
  j->written = from;
  convert(j, start, target, from);
}

static int enhanced_for(Java *j) {
  Lexer look = j->l;
  token_take(&look, "final");
  if (!skip_type(&look) || look.token.kind != TOK_NAME) {
    return 0;
  }
  lex_next(&look);
  return token_is(&look, ":");
}

static void block_with_parameters(Java *j, Name *parameters);
#include "statements.h"

static void switch_body(Java *j, int as_expression) {
  if (pattern_switch(j, as_expression)) {
    return;
  }
  int has_default = 0;
  Name *scope = j->locals;
  write_word(j, "switch (");
  expect(j, "(");
  size_t at = j->length;
  const char *selected = operation(j, 2);
  Name *selector = class_of(j, selected);
  if (holds_box(j, selected)) {
    unbox(j, at, selected);
  } else if (!strcmp(selected, "String") || (selector && selector->is_enum)) {
    j->boxes |= 1;
    wrap(j, at, "(", ") ?? $null()");
  }
  expect(j, ")");
  write_word(j, ")");
  expect(j, "{");
  write_word(j, "{");
  int listed = 0;
  while (!take(j, "}")) {
    if (listed || take(j, "case")) {
      write_word(j, "case");
      if (token_is(&j->l, "-") || token_is(&j->l, "+")) {
        write_word(j, j->l.token.text);
        next(j);
      }
      Token label = j->l.token;
      if (label.kind == TOK_NUMBER) {
        number_literal(j, label);
      } else if (label.kind == TOK_STRING) {
        if (j->l.source->text[label.start] == '\'') {
          character(j, label);
        } else {
          append(j, j->l.source->text + label.start, label.end - label.start);
        }
        next(j);
      } else {
        Name *constant = selector && selector->is_enum
                             ? find_member(j, selector->name, label.text, 0)
                             : NULL;
        if (selector && selector->is_enum && selector->prefix) {
          constant = lookup(members_of(j, selector), label.text);
        }
        if (constant) {
          next(j);
          write_word(j, static_name(j, selector));
          write_word(j, ".");
          write_word(j, constant->name);
        } else {
          operation(j, 3);
        }
      }
      if ((listed = take(j, ","))) {
        write_word(j, ":");
        continue;
      }
    } else if (take(j, "default")) {
      has_default = 1;
      write_word(j, "default");
    } else if (!as_expression) {
      statement(j);
      continue;
    } else {
      error(j, "expected a switch expression arm");
    }
    int arrow = take(j, "->");
    if (!arrow) {
      expect(j, ":");
    }
    write_word(j, ":");
    if (as_expression && arrow) {
      switch_arm(j);
    } else if (arrow) {
      statement(j);
      write_word(j, "break;");
    } else if (as_expression) {
      j->in_switch++;
      while (!token_is(&j->l, "case") && !token_is(&j->l, "default") &&
             !token_is(&j->l, "}")) {
        statement(j);
      }
      j->in_switch--;
    }
  }
  if (as_expression && !has_default) {
    /* The compiler of Java has seen that the cases cover every value. */
    write_word(j, "default: throw new Error('MatchException');");
  }
  write_word(j, "}");
  j->locals = scope;
}

static void statement_body(Java *j) {
  if (j->descriptor->is_record && token_is(&j->l, "this") && after(j, "(")) {
    /* Another constructor of the record, which is a method beside this one. */
    int lambda;
    next(j);
    typed_call(j, j->owner, "new",
               format(j, "this.$init%d", count_arguments(j, &lambda)));
    expect(j, ";");
    write_word(j, ";");
    return;
  }
  if (take(j, "synchronized")) {
    synchronized_body(j, NULL);
    return;
  }
  if (take(j, "assert")) {
    // Java launchers disable assertions by default. Parse and check both
    // operands while keeping their side effects out of ordinary execution.
    write_word(j, "if (false) { if (!(");
    expression(j, NULL);
    write_word(j, ")) throw new Error(");
    if (take(j, ":")) {
      write_word(j, "String(");
      expression(j, NULL);
      write_word(j, ")");
    }
    expect(j, ";");
    write_word(j, "); }");
    return;
  }
  if (take(j, ";")) {
    write_word(j, "{}");
    return;
  }
  if (j->l.token.kind == TOK_NAME && after(j, ":")) {
    write_word(j, identifier(j));
    expect(j, ":");
    write_word(j, ":");
    statement(j);
    return;
  }
  if (token_is(&j->l, "break") || token_is(&j->l, "continue")) {
    write_word(j, identifier(j));
    if (!token_is(&j->l, ";")) {
      write_word(j, identifier(j));
    }
    expect(j, ";");
    write_word(j, ";");
    return;
  }
  if (take(j, "switch")) {
    switch_body(j, 0);
    return;
  }
  if (take(j, "do")) {
    write_word(j, "do");
    statement(j);
    expect(j, "while");
    write_word(j, "while");
    arguments(j);
    expect(j, ";");
    write_word(j, ";");
    return;
  }
  if (take(j, "for")) {
    Name *scope = j->locals;
    expect(j, "(");
    write_word(j, "for (");
    if (enhanced_for(j)) {
      take(j, "final");
      const char *kind = signature_type(j), *key = identifier(j);
      expect(j, ":");
      size_t at = j->length;
      const char *iterated = operation(j, 2);
      expect(j, ")");
      Name *class = class_of(j, iterated);
      Name *iterator = class ? find_member(j, iterated, "iterator", 1) : NULL;
      size_t n = strlen(iterated), end = j->length;
      Name *next = iterator ? find_member(j, iterator->type, "next", 1) : NULL;
      const char *element = next                          ? next->type
                            : n && iterated[n - 1] == ']' ? piece(j, iterated, n - 2)
                                                          : "";
      kind = strcmp(kind, "var") || !*element ? kind : element;
      unsigned serial = ++j->serial;
      const char *taken =
          format(j, iterator ? "$each%u.next() as any" : "$each%u", serial);
      write_word(j, taken);
      convert(j, end, kind, element);
      const char *value = trimmed(j, end, j->length);
      j->length = end;
      const char *local = declare_local(j, key, kind);
      const char *typed =
          strcmp(kind, "var") ? format(j, ": %s", storage_type(j, kind)) : "";
      int changed = strcmp(value, taken) != 0;
      if (iterator) {
        wrap(j, at, format(j, "const $each%u = (", serial),
             format(j, ").iterator(); $each%u.hasNext();) { let %s%s = %s;", serial,
                    local, typed, value));
      } else if (changed) {
        wrap(j, at, format(j, "const $each%u of ", serial),
             format(j, ") { let %s%s = %s;", local, typed, value));
      } else {
        wrap(j, at, format(j, "let %s of ", local), ")");
      }
      statement(j);
      if (iterator || changed) {
        write_word(j, "}");
      }
      j->locals = scope;
      return;
    }
    if (take(j, ";")) {
      write_word(j, ";");
    } else {
      statement(j);
    }
    if (!token_is(&j->l, ";")) {
      expression(j, NULL);
    }
    expect(j, ";");
    write_word(j, ";");
    if (!token_is(&j->l, ")")) {
      do {
        if (j->updates) {
          write_word(j, ",");
        }
        j->updates = j->length + 1;
        expression(j, NULL);
      } while (take(j, ","));
      j->updates = 0;
    }
    expect(j, ")");
    write_word(j, ")");
    statement(j);
    j->locals = scope;
    return;
  }

  if (token_is(&j->l, "{")) {
    block(j);
    return;
  }
  if (token_is(&j->l, "if") || token_is(&j->l, "while")) {
    int conditional = token_is(&j->l, "if");
    write_word(j, j->l.token.text);
    next(j);
    arguments(j);
    statement(j);
    if (conditional && take(j, "else")) {
      write_word(j, "else");
      statement(j);
    }
    return;
  }
  if (j->in_switch && j->arms && token_is(&j->l, "yield") && !after(j, "=") &&
      !after(j, ".")) {
    next(j);
    yield_arm(j);
  } else if (take(j, "return")) {
    write_word(j, "return");
    if (token_is(&j->l, ";") && j->in_constructor) {
      write_word(j, "this");
    }
    if (!token_is(&j->l, ";") && !null_branch(j)) {
      expression(j, j->result);
      j->returned = j->written;
    }
  } else if (take(j, "throw")) {
    if (j->lambda_throws && token_is(&j->l, "new") && after(j, "Exception") &&
        strcmp(j->lambda_throws, "Exception") &&
        strcmp(j->lambda_throws, "Throwable")) {
      error(j, "unhandled checked exception in lambda");
    }
    write_word(j, "throw");
    expression(j, NULL);
  } else if (take(j, "try")) {
    if (take(j, "(")) {
      size_t at = j->length;
      resource_block(j);
      if (!token_is(&j->l, "catch") && !token_is(&j->l, "finally")) {
        return;
      }
      wrap(j, at, "try ", "");
    } else {
      write_word(j, "try");
      block(j);
    }
    if (!take(j, "catch")) {
      expect(j, "finally");
      write_word(j, "finally");
      block(j);
      return;
    }
    if (several_catches(j)) {
      catch_clauses(j);
      return;
    }
    expect(j, "(");
    const char *caught = identifier(j);
    while (take(j, ".")) {
      caught = format(j, "%s.%s", caught, identifier(j));
    }
    Name *caught_import = lookup(j->declared_types, caught);
    if (caught_import && caught_import->type &&
        (sql_error_type(caught_import->type) ||
         util_error_arity(caught_import->type) >= 0 ||
         diagnostic_arities(caught_import->type) ||
         io_error_type(caught_import->type) || naming_exception(caught_import->type))) {
      caught = caught_import->type;
    }
    if (!caught_import && lookup(j->imports, "java.sql") &&
        (!strcmp(caught, "SQLException") ||
         !strcmp(caught, "SQLFeatureNotSupportedException"))) {
      caught = format(j, "java.sql.%s", caught);
    }
    if (!strncmp(caught, "java.lang.", 10)) {
      caught += 10;
    }
    const char *variable = identifier(j);
    write_word(j, format(j, "catch (%s: any) {", variable));
    if (rs_packer_exception(j, caught)) {
      j->throwables = 1;
      write_word(j,
                 format(j,
                        "if (!(%s instanceof $JavaThrowable) || %s.typeName !== "
                        "'android.renderscript.RSIllegalArgumentException') throw %s;",
                        variable, variable, variable));
    } else if (naming_exception(caught)) {
      j->naming = 1;
      write_word(
          j,
          format(j, "if (!(%s instanceof $NameProblem) || !%s.matches('%s')) throw %s;",
                 variable, variable, caught, variable));
    } else if (diagnostic_arities(caught)) {
      j->diagnostics = j->throwables = 1;
      write_word(
          j,
          format(j,
                 "if (!(%s instanceof $Diagnostic) || %s.typeName !== '%s') throw %s;",
                 variable, variable, caught, variable));
    } else if (strcmp(caught, "Exception") && strcmp(caught, "RuntimeException")) {
      if (!throwable_named(j, caught) && util_error_arity(caught) < 0 &&
          !sql_error_type(caught)) {
        error(j, "unsupported exception type");
      }
      const char *simple = strrchr(caught, '.');
      if (!strcmp(caught, "StackOverflowError")) {
        /* The engine throws this one, with its own text. */
        write_word(j,
                   format(j,
                          "if ((%s as Error).message !== "
                          "'stack overflow (function call depth exceeded)') throw %s;",
                          variable, variable));
      } else {
        write_word(j, format(j, "if (!%s) throw %s;",
                             error_test(j, variable, simple ? simple + 1 : caught),
                             variable));
      }
    }
    expect(j, ")");
    Name *scope = j->locals;
    declare(j, &j->locals, variable, "$caught", 0);
    block(j);
    j->locals = scope;
    write_word(j, "}");
    if (take(j, "finally")) {
      write_word(j, "finally");
      block(j);
    }
    return;
  } else {
    modifiers(j);
    if (names_class(&j->l)) {
      size_t at = j->length;
      class_declaration(j, NULL, 1, NULL, 0);
      capture_instance(j, at, 1);
      return;
    }
    qualify(j);
    if ((sdk_package(&j->l) || token_is(&j->l, "com")) &&
        !lookup(j->locals, j->l.token.text) && !lookup(j->members, j->l.token.text)) {
      Lexer path = j->l;
      const char *owner = path.token.text;
      lex_next(&path);
      while (token_take(&path, ".") && path.token.kind == TOK_NAME) {
        owner = format(j, "%s.%s", owner, path.token.text);
        size_t at = path.token.start;
        lex_next(&path);
        if (((path.token.kind == TOK_NAME || token_is(&path, "[")) &&
             (awt_callback_type(owner) || awt_adapter_type(owner) ||
              !strcmp(owner, "java.awt.font.TextHitInfo") ||
              !strcmp(owner, "java.awt.AWTEventMulticaster") ||
              !strcmp(owner, "java.util.EventListener") || sync_type(owner) ||
              function_type(owner) || swing_text_type(owner) || awt_type(owner) ||
              swing_type(j, owner) || print_set_type(owner) ||
              print_value_type(owner) || data_buffer_type(owner) >= 0 ||
              sample_type(owner) || raster_type(owner) || image_type(owner) ||
              !strcmp(owner, "java.util.BitSet") ||
              !strcmp(owner, "java.util.HexFormat") || logging_type(owner) ||
              xml_transform_type(owner) || naming_type(owner) || midi_type(owner) ||
              image_stream_type(owner) || image_param_type(owner) ||
              serial_type(owner) || locale_type(owner) || scan_type(owner) ||
              text_format_type(owner) || net_type(j, owner) || management_type(owner) ||
              xml_stax_type(owner) || xml_sax_type(owner) || xml_dom_type(owner) ||
              xml_library_type(NULL, owner) || tree_type(owner) || bean_type(owner) ||
              row_type(owner) || sql_error_type(owner) ||
              util_error_arity(owner) >= 0 || diagnostic_arities(owner) ||
              io_error_type(owner) || sparse_array(j, owner) || rs_vector(j, owner) ||
              rs_packer(j, owner) || rs_matrix(j, owner) || print_geometry(owner) ||
              icu_unit_type(owner) || half_owner(j, owner) || graphics_kind(j, owner) ||
              rfc822_kind(j, owner) || style_span(j, owner) || health_unit(j, owner) ||
              speech_kind(owner) || exercise_kind(owner) || health_sample(owner) ||
              exercise_goal(owner) || goal_base(owner) >= 0)) ||
            (token_is(&path, "<") &&
             (future_type(owner) || function_type(owner) || collection_type(owner) ||
              sparse_array(j, owner)))) {
          while (j->l.token.start < at) {
            next(j);
          }
          j->l.token.text = owner;
          break;
        }
      }
    }
    Lexer look = j->l;
    lex_next(&look);
    int local = j->l.token.kind == TOK_NAME && !token_is(&j->l, "new") &&
                skip_type_arguments(&look, 0) &&
                (look.token.kind == TOK_NAME ||
                 (token_take(&look, "[") && token_is(&look, "]")));
    if (local) {
      const char *kind = signature_type(j);
      /* Raw SDK callback parameters may be opaque, but a local primitive
       * operator still needs its functional descriptor for lambda inference. */
      Name *ref = lookup(j->android_types, kind);
      if (ref && !strncmp(ref->type, "java.util.function.", 19) &&
          function_type(ref->type) && callback_record(j, 'R', ref->type)) {
        kind = ref->type;
      }
      int inferred = !strcmp(kind, "var");
      const char *shared = kind;
      write_word(j, "let");
      for (;;) {
        const char *key = identifier(j);
        kind = bracketed(j, shared);
        write_word(j, declare_local(j, key, kind));
        size_t named = j->length;
        if (!inferred) {
          /* Raw SDK actions also accept objects implementing the interface.
           * Keep the qualified Java type in locals for overload selection. */
          Name *action = lookup(j->android_actions, kind);
          if (action) {
            write_word(j, format(j, ": %s", action->type));
          } else {
            annotation(j, kind);
          }
          if (token_is(&j->l, "=") && after(j, "null") && !typed_null(j, kind) &&
              !integral(kind) && strcmp(kind, "boolean") && strcmp(kind, "float") &&
              strcmp(kind, "double") && strcmp(kind, "long")) {
            write_word(j, "| null");
          }
        }
        if (!inferred && !token_is(&j->l, "=") && !token_is(&j->l, ":")) {
          /* javac has proved that an assignment comes before each use. */
          wrap(j, named, "!", "");
        }
        if (take(j, "=")) {
          write_word(j, "=");
          if (!typed_null(j, kind) || !null_branch(j)) {
            expression(j, kind);
          }
        } else if (inferred) {
          error(j, "var requires an initializer");
        }
        if (inferred || !take(j, ",")) {
          break;
        }
        write_word(j, ",");
      }
    } else if (j->l.token.kind == TOK_NAME && after(j, "=") &&
               (lookup(j->locals, j->l.token.text) ||
                own_field(j->members, j->l.token.text))) {
      const char *name = identifier(j);
      Name *n = lookup(j->locals, name);
      if (!n && (n = own_field(j->members, name))) {
        write_word(j, n->is_static ? static_owner(j) : "this");
        write_word(j, ".");
      }
      write_word(j, n && n->base ? n->base : name);
      expect(j, "=");
      write_word(j, "=");
      if (!n || !n->type || numeric_rank(n->type) || !null_branch(j)) {
        expression(j, n ? n->type : NULL);
      }
    } else {
      expression(j, NULL);
    }
  }
  expect(j, ";");
  write_word(j, ";");
}

static void statement(Java *j) {
  if (++j->depth > 160) {
    error(j, "statement nesting too deep");
  }
  statement_body(j);
  j->depth--;
}

/* Whether the rest of the block still uses the variable NAME of a pattern, as it can
 * after "if (!(x instanceof Y y)) return;". */
static int used_later(Java *j, const char *name) {
  int depth = 0;
  Token before = j->last;
  for (Lexer look = j->l; look.token.kind != TOK_END && depth >= 0; lex_next(&look)) {
    if (token_is(&look, name) && strcmp(before.text, ".")) {
      static const char *const words[] = {"return", "throw", "else", "assert",
                                          "yield",  "case",  "do"};
      for (size_t i = 0; i < sizeof words / sizeof *words; i++) {
        if (!strcmp(before.text, words[i])) {
          return 1;
        }
      }
      return before.kind != TOK_NAME && strcmp(before.text, ">") &&
             strcmp(before.text, "]");
    }
    depth += token_is(&look, "{") - token_is(&look, "}");
    before = look.token;
  }
  return 0;
}

static void block_statement(Java *j) {
  static const char *const closed[] = {"if", "while", "for", "do", "return", "switch"};
  size_t start = j->length;
  Name *patterns = j->patterns;
  int own = 0;
  for (size_t i = 0; i < sizeof closed / sizeof *closed; i++) {
    own |= token_is(&j->l, closed[i]);
  }
  statement(j);
  for (Name *p = j->patterns; p != patterns; p = p->next) {
    own = own && !used_later(j, p->name);
  }
  if (own && j->patterns != patterns) {
    wrap(j, start, "", "}");
  }
  int opened = own && j->patterns != patterns;
  while (j->patterns != patterns) {
    Name *pattern = j->patterns;
    j->patterns = pattern->next;
    int again = 0; /* Two patterns of one statement can share a name. */
    for (Name *p = j->patterns; p != patterns; p = p->next) {
      if (!strcmp(p->name, pattern->name)) {
        again = 1;
        p->type = "any";
      }
    }
    if (!again) {
      wrap(j, start,
           format(j, "let %s = null as unknown as %s; ", pattern->name,
                  stored_type(j, pattern->type)),
           "");
    }
  }
  if (opened) {
    wrap(j, start, "{", "");
  }
}

#include "start_order.h"
#include "late_statics.h"
#include "constructors.h"
#include "default_methods.h"
#include "exceptions.h"

static void block_with_parameters(Java *j, Name *parameters) {
  if (++j->depth > 160) {
    error(j, "block nesting too deep");
  }
  Name *scope = j->locals;
  Name *types = j->declared_types;
  expect(j, "{");
  write_word(j, "{");
  for (Name *p = parameters; p; p = p->next) {
    if (!strcmp(p->type, "float")) {
      const char *name = p->base ? p->base : p->name;
      write_word(j, name);
      j->numeric |= 1;
      write_word(j, "= $javaF32(");
      write_word(j, name);
      write_word(j, ");");
    }
  }
  if (j->in_constructor == 1) {
    j->in_constructor = 2;
    write_word(j, j->constructor_first);
    constructor_prologue(j);
  }
  while (!take(j, "}")) {
    int abrupt = token_is(&j->l, "return") || token_is(&j->l, "throw") ||
                 token_is(&j->l, "continue") || token_is(&j->l, "break");
    block_statement(j);
    if (abrupt && !token_is(&j->l, "}")) {
      error(j, "unreachable statement");
    }
  }
  write_word(j, "}");
  j->locals = scope;
  j->declared_types = types;
  j->depth--;
}

static void block(Java *j) {
  block_with_parameters(j, NULL);
}

/* Long locals, parameters and results use the same checked conversions
 * as long array elements. Keep scalar casts separate. */
static const char *signature_type(Java *j) {
  if (token_is(&j->l, "long") && !after(j, "[")) {
    next(j);
    return "long";
  }
  return type(j);
}

/* Keep each functional parameter in declaration order for lambda inference. */
static Name *functional_parameters(Java scan) {
  scan.normalized = NULL;
  scan.buffer = NULL;
  scan.capacity = scan.length = 0;
  Name *head = NULL, **tail = &head;
  if (!take(&scan, "(") || token_is(&scan.l, ")")) {
    return NULL;
  }
  do {
    take(&scan, "final");
    const char *kind = signature_type(&scan);
    if (take(&scan, "...")) {
      kind = format(&scan, "%s[]", kind);
    }
    const char *key = identifier(&scan);
    kind = bracketed(&scan, kind);
    Name *arg = source_alloc(scan.l.source->arena, sizeof *arg);
    arg->name = key;
    arg->type = kind;
    *tail = arg;
    tail = &arg->next;
  } while (take(&scan, ","));
  expect(&scan, ")");
  return head;
}

/* In the declaration pass, skip ordinary body tokens. Let the lexer consume each
 * possible comment, escape or literal in full before consulting the next mask. The
 * ordinary parse still reads and checks every token in the body. */
static void body_token(Java *j) {
  Lexer *l = &j->l;
  if (!j->normalized) {
    l->at = next_mark(j, l->at, 0);
  }
  next(j);
}

/* Java member lookup is independent of declaration order. Collect names
 * before parsing initializers and method bodies, respecting nested blocks. */
static void skip_body(Java *j) {
  if (!token_is(&j->l, "{")) {
    error(j, "expected '{'");
  }
  int depth = 1;
  while (depth) {
    body_token(j);
    if (j->l.token.kind == TOK_END) {
      error(j, "unterminated block");
    }
    if (token_is(&j->l, "{")) {
      depth++;
    }
    if (token_is(&j->l, "}")) {
      depth--;
    }
  }
  next(j);
}

#include "records.h"

/* Distinct arities can share one allocation function without inspecting
 * erased runtime argument types. Initializers run once before the chosen body. */
static int fixed_arity(Java scan, const char **signature) {
  scan.normalized = NULL;
  scan.buffer = NULL;
  scan.length = scan.capacity = 0;
  expect(&scan, "(");
  int count = 0, variadic = 0;
  const char *types = NULL;
  while (!token_is(&scan.l, ")")) {
    take(&scan, "final");
    const char *parameter = signature_type(&scan);
    if (take(&scan, "...")) {
      variadic = 1;
      parameter = format(&scan, "%s[]", parameter);
    }
    identifier(&scan);
    parameter = bracketed(&scan, parameter);
    if (signature) {
      if (scan.descriptor && !scan.descriptor->is_interface) {
        Name *generic = lookup(scan.type_parameters, parameter);
        if (generic) {
          parameter = generic->type ? generic->type : "Object";
        }
      }
      const char *open = strchr(parameter, '<'), *close = strrchr(parameter, '>');
      if (open && close) { /* As in Java, type arguments do not tell overloads apart. */
        parameter =
            format(&scan, "%.*s%s", (int)(open - parameter), parameter, close + 1);
      }
      parameter = dispatch_type(&scan, parameter);
      types = count ? format(&scan, "%s,%s", types, parameter) : parameter;
    }
    count++;
    if (!take(&scan, ",")) {
      break;
    }
  }
  if (signature) {
    *signature = types;
  }
  return variadic ? -1 : count;
}

static void dispatch_constructors(Java *j) {
  write_word(j, "constructor(...$args: any[]) {");
  for (Name *a = j->descriptor->arities; a; a = a->next) {
    if (lookup(a->next, a->name) || *a->name == '-') {
      error(j, "constructors require distinct fixed arities");
    }
    write_word(j,
               format(j, "if ($args.length === %s) { this.$init%s(", a->name, a->name));
    for (int i = 0; i < atoi(a->name); i++) {
      write_word(j, format(j, "%s$args[%d]", i ? "," : "", i));
    }
    write_word(j, "); return this; }");
  }
  write_word(j, "throw new Error('NoSuchMethodError'); }");
}

/* To the comma or semicolon after a field, past its initial value. */
static void skip_initializer(Java *scan) {
  int depth = 0;
  while (scan->l.token.kind != TOK_END) {
    if (token_is(&scan->l, "{")) {
      skip_body(scan);
      continue;
    }
    if (!depth && (token_is(&scan->l, ",") || token_is(&scan->l, ";"))) {
      return;
    }
    depth += token_is(&scan->l, "(") || token_is(&scan->l, "[");
    depth -= token_is(&scan->l, ")") || token_is(&scan->l, "]");
    if (scan->l.token.kind == TOK_NAME && after(scan, "<")) {
      Lexer look = scan->l;
      lex_next(&look);
      if (skip_type_arguments(&look, 0)) {
        scan->l = look;
        continue;
      }
    }
    if (token_is(&scan->l, "}")) {
      break;
    }
    next(scan);
  }
  error(scan, "expected ';' or method body");
}

/* The classes inside CLASS, whose body LOOK enters and whose full name is BINARY.
 * Signatures around them can name them before CLASS itself is read. */
static Lexer inner_names(Java *j, Lexer look, Name *class, const char *binary,
                         int depth) {
  int member = 0, is_static = 0;
  do {
    is_static = token_is(&look, "static") ||
                (is_static && !token_is(&look, ";") && !token_is(&look, "}"));
    int instance = token_is(&look, "class") && !is_static && !class->is_interface,
        interface = token_is(&look, "interface");
    int declares = depth == 1 && !member && names_class(&look);
    depth += token_is(&look, "{") - token_is(&look, "}");
    member = token_is(&look, ".");
    lex_next(&look);
    if (!declares || look.token.kind != TOK_NAME) {
      continue;
    }
    const char *name = look.token.text;
    lex_next(&look);
    int generic = token_is(&look, "<");
    if (token_is(&look, "=") || token_is(&look, ";") || token_is(&look, ",") ||
        token_is(&look, ")")) {
      continue;
    }
    while (look.token.kind != TOK_END && !token_is(&look, "{")) {
      lex_next(&look);
    }
    declare(j, &class->inner, name, format(j, "%s$%s", binary, name), !instance);
    class->inner->is_interface = interface;
    class->inner->takes_arguments = generic;
    is_static = 0;
    look = inner_names(j, look, class->inner, class->inner->type, 0);
  } while (depth && look.token.kind != TOK_END);
  return look;
}

/* All variables of one field declaration, whose first name has been read. */
static void field_names(Java *j, Java *scan, const char *kind, const char *name,
                        int is_static) {
  for (;;) {
    const Name *same = named_member(j->members, name, 0);
    if (same && !same->is_method) {
      error(scan, "two fields have the same name");
    }
    declare(j, &j->members, name, bracketed(scan, kind), is_static);
    j->members->is_field = 1;
    j->members->arity = -1;
    j->members->is_final = scan->is_final;
    j->members->annotations = scan->annotations;
    j->members->access = scan->access | (j->descriptor->is_interface ? 1 + 8 + 16 : 0);
    Lexer value = scan->l;
    j->members->is_constant =
        scan->is_final && token_is(&value, "=") &&
        (numeric_rank(j->members->type) || !strcmp(j->members->type, "boolean") ||
         !strcmp(j->members->type, "char") || !strcmp(j->members->type, "String"));
    skip_initializer(scan);
    (is_static ? static_uses : startup_calls)(j, value, scan->l.token.start);
    if (!take(scan, ",")) {
      break;
    }
    name = identifier(scan);
  }
  expect(scan, ";");
}

static void class_names(Java *j) {
  Name *class = j->descriptor, *known = lookup(j->declared_types, j->owner);
  class->inner = known ? known->inner : NULL;
  if (!class->inner) {
    inner_names(j, j->l, class, j->owner, 1);
  }
  Java scan = *j;
  scan.normalized = NULL;
  scan.buffer = NULL;
  scan.capacity = scan.length = 0;
  Deferred **tail = &j->descriptor->deferred;
  while (!token_is(&scan.l, "}")) {
    if (take(&scan, ";")) {
      continue;
    }
    Lexer start = scan.l;
    int is_static = modifiers(&scan);
    if (names_class(&scan.l)) {
      is_static |= !token_is(&scan.l, "class") || j->descriptor->is_interface;
      next(&scan);
      const char *key = identifier(&scan);
      const char *binary_name = format(j, "%s$%s", j->owner, key);
      declare(j, &j->descriptor->nested, key, binary_name, is_static);
      declare(j, &j->declared_types, binary_name, NULL, is_static);
      Name *nested = j->declared_types;
      nested->simple = key;
      const Name *inner = lookup(j->descriptor->inner, key);
      nested->inner = inner ? inner->inner : NULL;
      if (!is_static) {
        nested->outer = j->descriptor;
      }
      while (!token_is(&scan.l, "{")) {
        if (scan.l.token.kind == TOK_END) {
          error(&scan, "missing nested class body");
        }
        next(&scan);
      }
      skip_body(&scan);
      *tail = source_alloc(j->l.source->arena, sizeof **tail);
      **tail = (Deferred){.start = start, .end = scan.l, .nested = nested};
      tail = &(*tail)->next;
      continue;
    }
    if (token_is(&scan.l, "{")) {
      Lexer body = scan.l;
      if (is_static) {
        j->descriptor->lazy = 1;
      }
      skip_body(&scan);
      (is_static ? static_uses : startup_calls)(j, body, scan.l.token.start);
      continue;
    }
    scan.type_parameters = j->type_parameters;
    parameterized(&scan, "", 1);
    if (j->descriptor->is_record && token_is(&scan.l, j->descriptor->simple) &&
        after(&scan, "{")) {
      next(&scan);
      skip_body(&scan);
      j->descriptor->constructors++;
      canonical_member(j);
      continue;
    }
    int constructor = token_is(&scan.l, j->descriptor->simple) && after(&scan, "(");
    if (constructor) {
      j->descriptor->constructors++;
    }
    const char *kind = constructor ? "void" : signature_type(&scan);
    Lexer named = scan.l;
    const char *name = identifier(&scan);
    if (constructor) {
      declare(j, &j->descriptor->arities, format(j, "%d", fixed_arity(scan, NULL)),
              NULL, 0);
      declare(j, &j->members, "new", "void", 1);
      j->members->is_method = 1;
      j->members->arguments = functional_parameters(scan);
      j->members->arity = fixed_arity(scan, NULL);
      j->members->access = scan.access;
      j->members->annotations = scan.annotations;
      j->members->variadic = j->members->arity < 0;
      j->members->steps = j->descriptor->constructors - 1;
      Deferred **last = &j->descriptor->starts;
      while (*last) {
        last = &(*last)->next;
      }
      *last = source_alloc(j->l.source->arena, sizeof **last);
      **last = (Deferred){.start = named};
    }
    int field = !constructor && !token_is(&scan.l, "(");
    if (j->descriptor->is_interface && field) {
      is_static = 1;
    }
    if (field) {
      field_names(j, &scan, kind, name, is_static);
    } else if (!constructor) {
      Name *previous = named_member(j->members, name, 1);
      previous = previous && previous->is_field ? NULL : previous;
      declare(j, &j->members, name, kind, is_static);
      Name *method = j->members;
      method->is_method = 1;
      method->is_private = scan.is_private;
      method->access = scan.access;
      method->annotations = scan.annotations;
      method->arity = fixed_arity(scan, &method->signature);
      method->variadic = method->arity < 0;
      method->arguments = functional_parameters(scan);
      if (j->descriptor->is_interface && method->arity == 1) {
        method->parameter = method->arguments->type;
      }
      method->is_final = scan.is_final;
      for (Name *v = scan.type_parameters; v != j->type_parameters; v = v->next) {
        declare(j, &method->parameters, v->name, v->type, 0);
      }
      if (previous) {
        for (Name *p = previous; p; p = lookup(p->next, name)) {
          if (p->is_field) {
            continue;
          }
          if (p->arity == method->arity && (!p->signature || !method->signature ||
                                            !strcmp(p->signature, method->signature))) {
            error(&scan, "overloads require distinct fixed parameter signatures");
          }
        }
        /* Only members sharing an arity need a typed slot. */
        method->by_arity = 1;
        for (Name *p = previous; p; p = lookup(p->next, name)) {
          if (p->is_field) {
            continue;
          }
          if (method->arity == p->arity) {
            method->by_arity = 0;
            p->by_arity = 0;
            p->overload = overload_name(j, p);
          } else if (!p->overload) {
            p->by_arity = 1;
            p->overload = overload_name(j, p);
          }
        }
        method->overload = overload_name(j, method);
      }
    }
    while (!field && scan.l.token.kind != TOK_END) {
      if (!constructor && token_is(&scan.l, "throws")) {
        Lexer look = scan.l;
        lex_next(&look);
        j->members->thrown = look.token.text;
      }
      if (j->descriptor->is_annotation && token_is(&scan.l, "default")) {
        next(&scan);
        skip_default(&scan, j->members);
      }
      if (token_is(&scan.l, "{")) {
        Lexer first = scan.l;
        lex_next(&first);
        if (constructor && token_take(&first, "this") && token_is(&first, "(")) {
          j->descriptor->delegates = 1;
        }
        j->members->is_default = j->descriptor->is_interface && !is_static;
        Lexer body = scan.l;
        skip_body(&scan);
        if (constructor) {
          startup_calls(j, body, scan.l.token.start);
        }
        if (!token_is(&scan.l, ";")) {
          break;
        }
      } else if (take(&scan, "}")) {
        error(&scan, "expected ';' or method body");
      } else if (take(&scan, ";")) {
        break;
      } else {
        next(&scan);
      }
    }
    if (j->descriptor->is_interface && !field) {
      int hidden = j->members->access & 2;
      j->members->access |= hidden                                ? 0
                            : is_static || j->members->is_default ? 1
                                                                  : 1 + 1024;
    }
    if (j->descriptor->is_interface && (is_static || j->members->is_default)) {
      *tail = source_alloc(j->l.source->arena, sizeof **tail);
      **tail = (Deferred){.start = start, .end = scan.l, .is_default = !is_static};
      tail = &(*tail)->next;
    }
  }
  if (j->descriptor->is_record) {
    implied_constructor(j);
  }
}

static void callback_annotation(Java *j, const char *name) {
  size_t n = strcspn(name, "[");
  const char *base = source_text(j->l.source->arena, name, n);
  Name *listener = lookup(j->android_listeners, base);
  int graphics = graphics_kind(j, base);
  Name *ref = lookup(j->android_types, base);
  if (ref && !strcmp(ref->type, "java.util.regex.Matcher")) {
    write_word(j, format(j, ": ($Matcher|null)%s", name + n));
  } else if (ref && !strcmp(ref->type, "java.io.File") && net_type(j, ref->type)) {
    enable_network_values(j);
    write_word(j, format(j, ": ($UnixFile|null)%s", name + n));
  } else if (graphics) {
    write_word(j, format(j, ": (%s|null)%s", graphics_type(j, graphics), name + n));
  } else if (listener) {
    write_word(j, format(j, ": (%s|null)%s", listener->type, name + n));
  } else {
    annotation(j, name);
  }
}

/* The type and the initial value of a field. */
/* The value of such a field is the same before its initializer runs. */
static int constant_field(Java *j, const Name *declared) {
  Lexer look = j->l;
  int literal = declared->is_final &&
                (look.token.kind == TOK_NUMBER || look.token.kind == TOK_STRING);
  lex_next(&look);
  return literal && (token_is(&look, ";") || token_is(&look, ","));
}

static void field(Java *j, const char *kind, const char *name, const Name *declared,
                  int is_static) {
  annotation(j, kind);
  write_word(j, "=");
  if (!take(j, "=")) {
    default_value(j, kind);
    return;
  }
  if (token_is(&j->l, "null") && (after(j, ";") || after(j, ",")) &&
      (is_static || !starts_late(j, j->descriptor))) {
    next(j);
    default_value(j, kind);
    return;
  }
  if (!is_static && starts_late(j, j->descriptor) && !constant_field(j, declared)) {
    default_value(j, kind);
    write_word(j, format(j, "; %s this.%s =", next_stage(j), name));
    if (!null_branch(j)) {
      expression(j, kind);
    }
    write_word(j, "; }");
    return;
  }
  int delay = is_static && j->descriptor->lazy && !declared->is_final;
  size_t end = is_static && !delay ? value_end(j) : 0;
  int late = end && starts_after_classes(j, end);
  if (delay) {
    write_word(j, format(j, "%s as any; static $step%d() { %s.%s =", initial(kind),
                         j->descriptor->steps++, j->owner, name));
  } else if (late) {
    write_word(j, format(j, "%s as any;", initial(kind)));
    late_start(j, name, end);
    write_word(j, format(j, "%s.%s =", j->owner, name));
  }
  expression(j, kind);
  if (delay || late) {
    write_word(j, "; }");
  }
}

static void member(Java *j, int interface) {
  if (take(j, ";")) {
    return;
  }
  int is_static = modifiers(j) || (j->descriptor->is_interface && !interface);
  if (is_static) {
    write_word(j, "static");
  }
  if (token_is(&j->l, "{")) {
    if (!is_static && starts_late(j, j->descriptor)) {
      write_word(j, next_stage(j));
      block(j);
      write_word(j, "}");
      return;
    }
    if (!is_static) {
      write_word(j, format(j, "'[[initializer:%u]]' = (() =>", ++j->serial));
    } else {
      write_word(j, format(j, "$step%d()", j->descriptor->steps++));
    }
    block(j);
    if (!is_static) {
      write_word(j, ")();");
    }
    return;
  }
  if (j->descriptor->is_record && token_is(&j->l, j->descriptor->simple) &&
      after(j, "{")) {
    next(j);
    canonical_constructor(j, 1);
    return;
  }
  int deferred = j->abstract && j->descriptor->is_enum;
  int abstract = j->abstract && !interface && !deferred;
  int native = j->is_native;
  int synchronized = j->synchronized;
  if (abstract) {
    write_word(j, "abstract");
  }
  Name *scope = j->type_parameters;
  const char *generics = parameterized(j, "", 1);
  int constructor = token_is(&j->l, j->descriptor->simple) && after(j, "(");
  int implementation = 0;
  const char *kind = constructor ? "void" : signature_type(j);
  size_t named = j->l.token.start;
  const char *name = identifier(j), *spoken = name, *enclosing_method = j->method;
  Name *method =
      constructor ? NULL : named_member(j->members, name, token_is(&j->l, "("));
  if (method && method->base) {
    name = method->base;
  }
  if (method && method->overload) {
    const char *signature = NULL;
    int count = fixed_arity(*j, &signature);
    Name *slot = resolve_arity(j, method, count);
    name = slot->by_arity ? slot->overload
                          : resolve_method(j, method, signature, count)->overload;
  }
  if (method && method->is_default && !interface) {
    implementation = 1;
    name = format(j, "$default$%s", name);
    generics = both_generics(j, j->descriptor->generics, generics);
  }
  int found = constructor && finds_constructor(j, j->descriptor);
  if (found) {
    int ordinal = 0;
    for (Deferred *d = j->descriptor->starts; d->start.token.start != named;
         d = d->next) {
      ordinal++;
    }
    write_word(j, constructor_body(j, ordinal));
  } else if (constructor && j->descriptor->constructors > 1) {
    write_word(j, format(j, "$init%d", fixed_arity(*j, NULL)));
  } else {
    write_word(j, constructor ? "constructor" : name);
    if (interface && method && loops_itself(j->descriptor, method)) {
      write_word(j, "?");
    }
  }
  if (*generics && !constructor) {
    write_word(j, generics);
  }
  if (!take(j, "(")) {
    for (;;) {
      field(j, bracketed(j, kind), name, method, is_static);
      write_word(j, ";");
      if (!take(j, ",")) {
        break;
      }
      method = named_member(j->members, identifier(j), 0);
      name = method->base;
      write_word(j, is_static ? "static" : "");
      write_word(j, name);
    }
    expect(j, ";");
    return;
  }
  /* A scanner reduces the most recent child with the prior result. Either
   * result can be null, including after visiting a syntactic leaf. */
  const char *base = j->descriptor->base;
  int reduction =
      base && !is_static && !strcmp(name, "reduce") &&
      (!strcmp(base, "$JavaTreeScanner") || !strcmp(base, "$JavaDocTreeScanner"));
  int enclosing_main = j->in_main;
  j->in_main = is_static && !j->descriptor->lexical && !strcmp(name, "main");
  int enclosing_instance = j->in_instance;
  j->in_instance = !is_static;
  j->result = kind;
  j->locals = j->descriptor->captures;
  write_word(j, "(");
  if (implementation) {
    write_word(j, format(j, "this: %s", own_kind(j, j->descriptor)));
    if (!token_is(&j->l, ")")) {
      write_word(j, ",");
    }
  }
  if (constructor && j->descriptor->outer && !found) {
    write_word(j, format(j, "$enclosing: %s", own_kind(j, j->descriptor->outer)));
    if (!token_is(&j->l, ")")) {
      write_word(j, ",");
    }
  }
  if (!token_is(&j->l, ")")) {
    for (;;) {
      take(j, "final");
      const char *parameter = signature_type(j);
      int variadic = take(j, "...");
      if (variadic) {
        write_word(j, "...");
        parameter = format(j, "%s[]", parameter);
      }
      const char *key = identifier(j);
      parameter = bracketed(j, parameter);
      if (constructor && *generics) {
        for (Name *v = j->type_parameters; v != scope; v = v->next) {
          if (!strcmp(v->name, parameter)) {
            parameter = v->type ? v->type : "Object";
          }
        }
      }
      write_word(j, declare_local(j, key, parameter));
      Name *action = lookup(j->android_actions, parameter);
      if (action) {
        write_word(j, format(j, ": %s|null", action->type));
      } else {
        callback_annotation(j, parameter);
        if (reduction) {
          write_word(j, "|null");
        }
        size_t n = strcspn(parameter, "[");
        if (!variadic && parameter[n] &&
            lookup(j->android_types, source_text(j->l.source->arena, parameter, n))) {
          j->locals->nullable_array = 1;
          write_word(j, "|null");
        }
      }
      if (!take(j, ",")) {
        break;
      }
      write_word(j, ",");
    }
  }
  expect(j, ")");
  write_word(j, ")");
  if (!constructor) {
    callback_annotation(j, kind);
    if (reduction) {
      write_word(j, "|null");
    }
  }
  if (take(j, "throws")) {
    do {
      reference(j, 0);
      identifier(j);
    } while (take(j, ","));
  }
  if (native) {
    expect(j, ";");
    write_word(j, native_body(j, name));
  } else if (synchronized) {
    synchronized_body(j, is_static ? j->owner : "this");
  } else if (deferred) {
    /* Every constant of such an enumeration has a body that overrides this. */
    expect(j, ";");
    write_word(j, "{ throw new Error('AbstractMethodError'); }");
  } else if (interface && token_is(&j->l, "{")) {
    skip_body(j);
    j->consumed = j->l.token.start;
    write_word(j, ";");
  } else if (interface || abstract) {
    if (j->descriptor->is_annotation && take(j, "default")) {
      skip_default(j, NULL);
    }
    expect(j, ";");
    write_word(j, ";");
  } else {
    j->method = constructor ? "new" : spoken;
    /* What a constructor does first is part of its block, where super() has to be. */
    j->in_constructor = constructor;
    const char *first = "";
    if (constructor && j->descriptor->outer && !found) {
      first = j->descriptor->base ? format(j, "%s.$enclosing = $enclosing;", j->owner)
                                  : "this.$outer = $enclosing;";
    }
    if (j->descriptor->lazy && constructor) {
      first = format(j, "%s.$initialize(); %s", j->owner, first);
    }
    j->constructor_first = first;
    if (j->descriptor->lazy && is_static) {
      write_word(j, format(j, "{ %s.$initialize();", j->owner));
    }
    size_t body = j->l.token.start;
    block_with_parameters(j, constructor ? NULL : j->locals);
    if (j->in_main && j->locals) {
      j->reads_arguments |= body_names(j, body, j->locals->name);
    }
    if (j->descriptor->lazy && is_static) {
      write_word(j, "}");
    }
    j->in_constructor = 0;
    j->method = enclosing_method;
    record_frame(j, named, constructor ? "<init>" : spoken);
  }
  if (j->in_main) {
    int starts = !strcmp(kind, "void") && j->locals && !j->locals->next &&
                 !strcmp(j->locals->type, "String[]");
    if (starts && (!j->entry || names_file(j, j->owner))) {
      j->entry = j->owner;
    }
    j->other_main |= !starts;
  }
  if (is_static && !strcmp(name, "zx_view")) {
    if (j->view || !strcmp(kind, "void") || j->locals) {
      error(j, "expected one static Object zx_view()");
    }
    j->view = j->owner;
  }
  j->in_main = enclosing_main;
  j->in_instance = enclosing_instance;
  j->locals = NULL;
  j->type_parameters = scope;
}

/* Whether this file has the name of CLASS. */
static int names_file(Java *j, const char *class) {
  const char *path = j->original->path, *slash = strrchr(path, '/');
  const char *name = slash ? slash + 1 : path;
  size_t length = strlen(class);
  return !strncmp(name, class, length) && !strcmp(name + length, ".java");
}

/* Unicode escapes precede tokenization, even inside comments. Only an
 * eligible backslash starts an escape. Map translated bytes back to their
 * spelling when the shared checker reports a source location. */
static void unicode_input(Java *j) {
  Source *original = j->l.source;
  const char *text = original->text;
  if (!strstr(text, "\\u")) {
    return;
  }
  size_t size = original->length;
  char *bytes = source_alloc(original->arena, size + 1);
  /* Count candidates before translation. Ineligible backslashes can only
   * overestimate the count. Each actual escape consumes at least six bytes. */
  size_t candidates = 0;
  for (size_t i = 0; i + 1 < size;) {
    const char *slash = memchr(text + i, '\\', size - i - 1);
    if (!slash) {
      break;
    }
    candidates += slash[1] == 'u';
    i = (size_t)(slash - text) + 1;
  }
  if (candidates > size / 6) {
    candidates = size / 6;
  }
  if (candidates > SIZE_MAX / sizeof *j->escapes) {
    zx_error("Java source too large");
  }
  j->escapes = source_alloc(original->arena, candidates * sizeof *j->escapes);
  size_t n = 0, slashes = 0;
  int escaped = 0;
  for (size_t i = 0; i < size;) {
    if (text[i] != '\\') {
      const char *slash = memchr(text + i, '\\', size - i);
      size_t end = slash ? (size_t)(slash - text) : size;
      memcpy(bytes + n, text + i, end - i);
      n += end - i;
      i = end;
      slashes = 0;
      escaped = 0;
      continue;
    }
    size_t at = i, start = n;
    unsigned c = '\\';
    i++;
    if (i < size && text[i] == 'u' && (escaped || !(slashes % 2))) {
      while (i < size && text[i] == 'u') {
        i++;
      }
      c = 0;
      for (int k = 0; k < 4; k++) {
        if (i == size || !text[i] || !strchr("0123456789abcdefABCDEF", text[i])) {
          source_error(original, at, "Java: invalid Unicode escape");
        }
        unsigned d = (unsigned char)text[i++];
        c = 16 * c + (d <= '9' ? d - '0' : (d | 32) - 'a' + 10);
      }
      if (c >= 2048) {
        bytes[n++] = (char)(224 | (c >> 12));
        bytes[n++] = (char)(128 | ((c >> 6) & 63));
      } else if (c >= 128) {
        bytes[n++] = (char)(192 | (c >> 6));
      }
      escaped = 1;
    } else {
      escaped = 0;
    }
    slashes = c == '\\' ? slashes + 1 : 0;
    bytes[n++] = (char)(escaped && c >= 128 ? 128 | (c & 63) : c);
    if (escaped) {
      j->escapes[j->escape_count++] = (UnicodeEscape){start, n, i};
    }
  }
  bytes[n] = 0;
  Source *input = source_alloc(original->arena, sizeof *input);
  *input = (Source){original->path, bytes, n, original->arena};
  j->l.source = input;
}

/* Blanks the types in Name.<Type>method() and Name::<Type>method, which the arguments
 * and the use of the result tell as well. */
static void explicit_types(Java *j) {
  Source *original = j->l.source;
  if (!strstr(original->text, ".<") && !strstr(original->text, "::<")) {
    return;
  }
  Source *input = source_alloc(original->arena, sizeof *input);
  char *bytes = (char *)source_text(original->arena, original->text, original->length);
  *input = (Source){original->path, bytes, original->length, original->arena};
  Lexer l = {.source = original, .rules = &java_lexer_rules};
  lex_next(&l);
  while (l.token.kind != TOK_END) {
    int member = token_is(&l, ".") || token_is(&l, ":");
    lex_next(&l);
    if (!member || !token_is(&l, "<")) {
      continue;
    }
    size_t start = l.token.start;
    for (int depth = 1; depth > 0 && l.token.kind != TOK_END;) {
      lex_next(&l);
      const char *text = original->text + l.token.start;
      depth += token_is(&l, "<");
      if (*text == '>') {
        depth -= (int)strspn(text, ">");
      }
    }
    lex_next(&l);
    for (size_t i = start; i < l.token.start; i++) {
      bytes[i] = bytes[i] == '\n' ? '\n' : ' ';
    }
  }
  j->l.source = input;
}

/* From the start of an annotation: whether it is one, which LOOK then stands behind. */
static int skip_annotation(Lexer *look) {
  lex_next(look);
  if (token_is(look, "interface")) {
    return 0;
  }
  do {
    lex_next(look);
  } while (token_take(look, ".") && look->token.kind == TOK_NAME);
  if (token_is(look, "(")) {
    skip_part(look, "(", ")");
  }
  return 1;
}

/* Whether a type comes after the word of LOOK, or a list of them. */
static int before_types(const Lexer *look) {
  return token_is(look, "extends") || token_is(look, "implements") ||
         token_is(look, "throws") || token_is(look, "permits") ||
         token_is(look, "instanceof") || token_is(look, "new");
}

/* Blanks the annotations of parameters, types and variables in parentheses up to the
 * end of a block. None of them has an effect when the program runs. */
static void use_annotations(Lexer *look, char *bytes) {
  int round = 0, angle = 0, types = 0;
  while (look->token.kind != TOK_END) {
    if (token_take(look, "}")) {
      return;
    }
    if (token_take(look, "{")) {
      use_annotations(look, bytes);
      angle = types = 0;
      continue;
    }
    if (token_is(look, "@")) {
      size_t start = look->token.start;
      if (skip_annotation(look) && (round > 0 || angle > 0 || types ||
                                    token_is(look, "[") || token_is(look, "..."))) {
        for (size_t i = start; i < look->token.start; i++) {
          bytes[i] = bytes[i] == '\n' ? '\n' : ' ';
        }
      }
      continue;
    }
    round += token_is(look, "(") - token_is(look, ")");
    const char *text = bytes + look->token.start;
    angle = token_is(look, ";") ? 0
            : *text == '<'      ? angle + (text[1] != '=' && text[1] != '<')
            : *text == '>'      ? angle - (int)strspn(text, ">")
                                : angle;
    angle = angle < 0 ? 0 : angle;
    types = before_types(look) || (types && !token_is(look, ";"));
    lex_next(look);
  }
}

static void inner_annotations(Java *j) {
  Source *original = j->l.source;
  if (!strchr(original->text, '@')) {
    return;
  }
  Source *input = source_alloc(original->arena, sizeof *input);
  char *bytes = (char *)source_text(original->arena, original->text, original->length);
  *input = (Source){original->path, bytes, original->length, original->arena};
  Lexer look = {.source = original, .rules = &java_lexer_rules};
  lex_next(&look);
  while (look.token.kind != TOK_END) {
    use_annotations(&look, bytes);
  }
  j->l.source = input;
}

/* Member types are emitted with Java binary names outside the enclosing
 * declaration. Parse them after their owner's full member list is known.
 * Local and anonymous classes stay inside the block that captures their locals. */
/* A base class has to exist before a class that extends it. */
static void deferred_class(Java *j, Deferred *parts, Deferred *part, int local) {
  if (!part->nested || part->written) {
    return;
  }
  part->written = 1;
  Name *unit = lookup(j->units, part->nested->name);
  if (unit && unit->base) {
    for (Deferred *other = parts; other; other = other->next) {
      if (other->nested && !strcmp(other->nested->name, unit->base)) {
        deferred_class(j, parts, other, local);
      }
    }
  }
  j->l = part->start;
  j->consumed = j->l.token.start;
  modifiers(j);
  class_declaration(j, part->nested, local, NULL, 0);
}

static void class_declaration(Java *j, Name *nested, int local, const char *anonymous,
                              int arity) {
  if (++j->depth > 160) {
    error(j, "class nesting too deep");
  }
  Java scope = *j;
  size_t started = j->l.token.start;
  j->lambdas = 0;
  j->method = NULL;
  int interface = !anonymous && take(j, "interface");
  int record = !anonymous && !interface && take(j, "record");
  int enumeration = !anonymous && !interface && !record && take(j, "enum");
  if (!anonymous && !interface && !record && !enumeration) {
    expect(j, "class");
  }
  if (!local) {
    write_word(j, "export");
  }
  int open = !interface && !anonymous && j->abstract;
  write_word(j, interface ? "interface" : open ? "abstract class" : "class");
  const char *simple =
      anonymous ? format(j, "$anonymous%u", ++j->serial) : identifier(j);
  j->owner = nested ? nested->name : simple;
  if (!nested) {
    declare(j, &j->declared_types, j->owner, NULL, 0);
  }
  j->descriptor = nested ? nested : j->declared_types;
  j->descriptor->simple = simple;
  j->descriptor->lexical = scope.descriptor;
  j->descriptor->is_local = local && !nested;
  j->descriptor->is_abstract = open;
  if (!nested && scope.descriptor && (local || anonymous)) {
    j->descriptor->binary = local_binary(j, scope.descriptor, anonymous ? "" : simple);
  }
  j->descriptor->self = ++j->serial;
  if (!anonymous) {
    j->descriptor->annotations = j->annotations;
    check_class_annotations(j, j->descriptor);
  }
  if (local) {
    j->descriptor->captures = scope.locals;
  }
  j->locals = NULL;
  j->descriptor->is_interface = interface;
  j->descriptor->is_final = j->is_final || record || enumeration;
  j->descriptor->is_record = record;
  j->descriptor->is_enum = enumeration;
  if (scope.declares_annotation) {
    annotation_traits(j->descriptor, scope.annotations);
  }
  j->descriptor->access = scope.access;
  class_access(j->descriptor, nested && nested->is_static);
  j->members = NULL;
  j->descriptor->around =
      local || !nested || !nested->is_static ? scope.type_parameters : NULL;
  j->type_parameters = NULL;
  if (!anonymous) {
    const char *declared = parameterized(j, j->owner, 1);
    const Name *outer = j->descriptor->outer;
    j->descriptor->generics = outer_parameters(j, outer, declared + strlen(j->owner));
    write_word(j, j->owner);
    write_word(j, j->descriptor->generics);
  } else {
    Name *base = class_of(j, anonymous);
    if (function_type(anonymous)) {
      /* The interface's own methods stay reachable from generated helpers. */
      j->functions |= 1;
      write_word(j, "extends $JavaFn");
      declare(j, &j->descriptor->interfaces, anonymous, NULL, 0);
    } else if (base ? !base->is_interface : !implemented_by_shape(j, anonymous)) {
      write_word(j, "extends");
      write_word(j, base && base->prefix ? library_base(j, anonymous)
                                         : written_class_value(j, anonymous));
      j->descriptor->base = anonymous;
    } else if (arity) {
      error(j, "anonymous interface implementation has no superclass arguments");
    }
  }
  j->descriptor->parameters = j->type_parameters;
  if (record) {
    record_header(j);
  }
  if (!anonymous && take(j, "extends")) {
    int written = 0;
    do {
      reference(j, !interface);
      const char *base = type(j);
      Name *parent = lookup(j->declared_types, base);
      if (parent && parent->is_final) {
        error(j, "cannot extend final class");
      }
      if (parent && parent->permitted &&
          !lookup(parent->permitted, simple_name(j->owner))) {
        error(j, "subtype not permitted");
      }
      j->descriptor->base = base;
      if (interface && implemented_by_shape(j, base)) {
        declare(j, &j->descriptor->interfaces, base, NULL, 0);
        if (take(j, ",")) {
          continue;
        }
        break;
      }
      write_word(j, written++ ? "," : "extends");
      Name *listener = lookup(j->android_listeners, base);
      const char *adapter = awt_adapter_type(parent ? parent->type : base);
      int direct = 0;
      if (!interface && throwable_base(j, j->descriptor, &direct) && direct) {
        j->own_errors = j->throwables = j->error_text = 1;
        write_word(j, "$OwnError");
      } else if (adapter) {
        j->awt_adapters = 1;
        write_word(j, adapter);
      } else if (parent && parent->type &&
                 (ui_delegate_type(j, parent->type) || synth_type(parent->type) ||
                  !strcmp(parent->type, "javax.imageio.metadata.IIOMetadataNode") ||
                  !strcmp(parent->type, "javax.swing.filechooser.FileView"))) {
        write_word(j, mapped_type(j, base));
      } else if (parent && parent->type &&
                 !strcmp(parent->type, "java.awt.AWTEventMulticaster")) {
        j->awt_multicast = 1;
        write_word(j, "$AwtMulticaster");
      } else if ((parent && parent->library) || bound_class(j, base)) {
        write_word(j, library_base(j, base));
      } else {
        write_word(j, listener ? listener->type : written_class_value(j, base));
      }
      if (interface) {
        declare(j, &j->descriptor->interfaces, base, NULL, 0);
      }
      if (!interface || !take(j, ",")) {
        break;
      }
    } while (1);
  }
  Name *interfaces = NULL;
  if (anonymous && !j->descriptor->base && !function_type(anonymous)) {
    declare(j, &interfaces,
            source_text(j->original->arena, anonymous, strcspn(anonymous, "<")), NULL,
            0);
    declare(j, &j->descriptor->interfaces, anonymous, NULL, 0);
  }
  if (!anonymous && take(j, "implements")) {
    int written = 0;
    do {
      const char *implemented = type(j);
      declare(j, &j->descriptor->interfaces, implemented, NULL, 0);
      if (implemented_by_shape(j, implemented)) {
        continue;
      }
      write_word(j, written++ ? "," : "implements");
      Name *parent = lookup(j->declared_types, implemented);
      if (parent && parent->permitted &&
          !lookup(parent->permitted, simple_name(j->owner))) {
        error(j, "implementor not permitted");
      }
      const char *callback = awt_callback_type(parent ? parent->type : implemented);
      Name *action = lookup(j->android_actions, implemented);
      if (!action) {
        action = lookup(j->android_listeners, implemented);
      }
      if (parent && parent->library) {
        write_word(j, mapped_type(j, implemented));
      } else if (action) {
        write_word(j, action->type);
      } else if (callback) {
        j->awt_multicast = 1;
        write_word(j, callback);
      } else if (parent && parent->type && bean_interface(parent->type)) {
        j->events = 1;
        write_word(j, bean_interface(parent->type));
      } else if (!strcmp(implemented, "CharSequence") && !parent) {
        j->char_sequences = 1;
        write_word(j, "$JavaSequence");
      } else {
        write_word(j, written_type(j, implemented));
      }
      declare(j, &interfaces,
              source_text(j->original->arena, implemented, strcspn(implemented, "<")),
              NULL, 0);
    } while (take(j, ","));
  }
  if (!anonymous && take(j, "permits")) {
    do {
      declare(j, &j->descriptor->permitted, simple_name(type(j)), NULL, 0);
    } while (take(j, ","));
  }
  if (!anonymous) {
    expect(j, "{");
  }
  write_word(j, "{");
  if (anonymous && function_type(anonymous)) {
    const char *method = function_type(anonymous)->method;
    write_word(j, format(j,
                         "constructor() { super(null); this.call = (...a: any[]) => "
                         "(this as any).%s(...a); }",
                         method));
  }
  if (anonymous && j->descriptor->base) {
    write_word(j, "constructor(");
    for (int i = 0; i < arity; i++) {
      write_word(j, format(j, "%s$a%d: any", i ? "," : "", i));
    }
    int late = starts_late(j, j->descriptor), passed = late && late_base(j);
    write_word(j, ") {");
    bound_later(j);
    write_word(j, passed ? "super('$later'" : "super(");
    for (int i = 0; i < arity; i++) {
      write_word(j, format(j, "%s$a%d", i || passed ? "," : "", i));
    }
    write_word(j, ");");
    write_word(j, late ? format(j, "this.$start$%s(); }", j->owner) : "}");
  }
  if (enumeration) {
    enum_constants(j);
  }
  class_names(j);
  if (j->descriptor->base && j->synth) {
    Name *base = lookup(j->declared_types, j->descriptor->base);
    if (base &&
        (base->synth_painter ||
         (base->type && !strcmp(base->type, "javax.swing.plaf.synth.SynthPainter")))) {
      j->descriptor->synth_painter = 1;
      synth_painter_slots(j, &j->members);
    }
  }
  j->descriptor->members = j->members;
  for (Name *m = j->members; m; m = m->next) {
    if (m->is_field) {
      m->base = field_storage(j, j->descriptor, m);
    } else if (m->is_method && !m->is_static) {
      const char *slot = method_slot(j, j->descriptor, m);
      *(m->overload ? &m->overload : &m->base) = slot;
    }
  }
  library_overloads(j);
  if (finds_constructor(j, j->descriptor)) {
    find_constructor(j);
  } else if (j->descriptor->constructors > 1) {
    dispatch_constructors(j);
  }
  if (record) {
    record_members(j);
  }
  if (enumeration) {
    enum_methods(j);
  }
  if (!anonymous && !local) {
    plain_text(j);
  }
  j->descriptor->members = j->members;
  if (interface) {
    write_word(j, format(j, "%s?:unknown;", class_marker(j, j->owner, 1)));
  }
  if (j->descriptor->lazy) {
    write_word(
        j,
        format(j, "'[[initialize:%s]]' = (() => { %s.$initialize(); return true; })();",
               j->owner, j->owner));
  }
  int classes = j->class_objects || java_program(j, j->original->path);
  if (classes && interface && !j->descriptor->is_local) {
    class_object(j, j->owner);
  }
  if (!interface) {
    for (Name *n = interfaces; n; n = n->next) {
      if (j->source_visitors) {
        source_node_defaults(j, n->name);
      }
    }
    Name *written = NULL;
    interface_markers(j, j, interfaces, &written);
    if (classes) {
      /* Reflection metadata is internal. Its recursive descriptor shape is not
       * part of the instance contract a separately compiled client consumes. */
      write_word(j, format(j, "$javaClass?: unknown = %s;",
                           j->descriptor->binary ? "null" : class_object(j, j->owner)));
    }
    write_word(j, class_marker(j, j->owner, 1));
    write_word(j, "= true;");
    throwable_names(j);
  }
  if (interface) {
    for (Name *m = j->members; m; m = m->next) {
      if (m->is_static || m->is_default) {
        continue;
      }
      if (j->descriptor->functional) {
        j->descriptor->functional = NULL;
        break;
      }
      j->descriptor->functional = m;
    }
  }
  if (j->descriptor->outer) {
    write_word(j,
               format(j, "static $enclosing: any = null; $outer: %s = %s.$enclosing;",
                      own_kind(j, j->descriptor->outer), j->owner));
    if (!j->descriptor->constructors && !starts_late(j, j->descriptor)) {
      write_word(j, format(j, "constructor($enclosing: %s) {",
                           own_kind(j, j->descriptor->outer)));
      if (j->descriptor->base) {
        write_word(j, format(j, "%s.$enclosing = $enclosing;", j->owner));
        base_constructor(j);
      }
      write_word(j, "this.$outer = $enclosing; }");
    }
  }
  if (!anonymous && !j->descriptor->constructors && starts_late(j, j->descriptor)) {
    late_constructor(j);
  }
  Name *plain = interface || j->descriptor->lazy ? NULL : write_plain_statics(j);
  Deferred *part = j->descriptor->deferred;
  while (!take(j, "}")) {
    if (skip_plain_static(j, plain)) {
      continue;
    }
    if (part && part->start.token.start == j->l.token.start) {
      if (part->is_default) {
        member(j, interface);
      }
      j->l = part->end;
      j->consumed = j->l.token.start;
      part = part->next;
    } else {
      member(j, interface);
    }
  }
  if (!interface) {
    inherit_defaults(j);
  }
  if (starts_late(j, j->descriptor)) {
    start_method(j);
  }
  if (open) {
    open_methods(j);
  }
  if (j->descriptor->lazy) {
    write_word(j, format(j,
                         "static $start(): typeof %s { %s.$initialize(); return %s; } "
                         "static $state = 0; static $initialize(): void { if "
                         "(%s.$state === 3) throw new Error('NoClassDefFoundError'); "
                         "if (%s.$state === 0) { %s.$state = 1; try {",
                         j->owner, j->owner, j->owner, j->owner, j->owner, j->owner));
    Name *first = source_base_class(j, j->descriptor);
    if (first && first->lazy) {
      write_word(j, format(j, "%s.$initialize();",
                           written_class_value(j, j->descriptor->base)));
    }
    for (int i = 0; i < j->descriptor->steps; i++) {
      write_word(j, format(j, "%s.$step%d();", j->owner, i));
    }
    write_word(j, format(j, "%s.$state = 2; } catch(e) { %s.$state = 3; throw e; } } }",
                         j->owner, j->owner));
  }
  write_word(j, "}");
  Lexer end = j->l;
  int companion = 0;
  for (part = j->descriptor->deferred; part; part = part->next) {
    if (part->nested) {
      continue;
    }
    if (!companion++) {
      write_word(j, format(j, "class $static$%s {", j->owner));
    }
    j->l = part->start;
    j->consumed = j->l.token.start;
    member(j, 0);
  }
  if (companion) {
    write_word(j, format(j, "} %sconst %s = $static$%s;", local ? "" : "export ",
                         j->owner, j->owner));
  }
  Name *unit = lookup(j->units, j->owner);
  if (unit) {
    unit->written = 1;
  }
  for (part = j->descriptor->deferred; part; part = part->next) {
    deferred_class(j, j->descriptor->deferred, part, local);
  }
  if (j->descriptor->is_annotation) {
    annotation_defaults(j, j->descriptor);
  }
  j->last_class = j->descriptor;
  j->l = end;
  j->consumed = end.token.start;
  record_frame(j, started, "<clinit>");
  j->lambdas = scope.lambdas;
  j->method = scope.method;
  j->owner = scope.owner;
  j->descriptor = scope.descriptor;
  j->members = scope.members;
  j->locals = scope.locals;
  j->type_parameters = scope.type_parameters;
  j->result = scope.result;
  j->in_constructor = scope.in_constructor;
  if (anonymous) {
    j->declared_types = scope.declared_types;
  }
  j->depth--;
}

/* The normal parser validates the entry signature first. Only a class with
 * no other members, inheritance or initialization and only literal calls
 * can discard both the class and the unobserved argument array. */
static Node *print_entry(Java *j, Lexer tokens) {
  token_take(&tokens, "public");
  token_take(&tokens, "final");
  if (!token_take(&tokens, "class") || tokens.token.kind != TOK_NAME ||
      token_is(&tokens, "System")) {
    return NULL;
  }
  lex_next(&tokens);
  if (!token_take(&tokens, "{")) {
    return NULL;
  }
  token_take(&tokens, "public");
  if (!token_take(&tokens, "static") || !token_take(&tokens, "void") ||
      !token_take(&tokens, "main") || !token_take(&tokens, "(") ||
      !token_take(&tokens, "String") || !token_take(&tokens, "[") ||
      !token_take(&tokens, "]") || tokens.token.kind != TOK_NAME ||
      token_is(&tokens, "System")) {
    return NULL;
  }
  lex_next(&tokens);
  if (!token_take(&tokens, ")") || !token_take(&tokens, "{")) {
    return NULL;
  }
  PrintProgram program = {0};
  while (token_is(&tokens, "System")) {
    size_t at = tokens.token.start;
    lex_next(&tokens);
    if (!token_take(&tokens, ".") || !token_take(&tokens, "out") ||
        !token_take(&tokens, ".") || !token_take(&tokens, "println") ||
        !token_take(&tokens, "(")) {
      return NULL;
    }
    Token literal = tokens.token;
    const char *spelling = tokens.source->text + literal.start;
    if (literal.kind != TOK_STRING || *spelling != '"' ||
        (literal.end - literal.start >= 6 && !memcmp(spelling, "\"\"\"", 3))) {
      return NULL;
    }
    lex_next(&tokens);
    if (!token_take(&tokens, ")") || !token_take(&tokens, ";")) {
      return NULL;
    }
    source_append_print(
        &program, j->original, original_offset(j, at),
        source_text(j->original->arena, literal.text, literal.text_length),
        literal.text_length);
  }
  return token_take(&tokens, "}") && token_take(&tokens, "}") &&
                 tokens.token.kind == TOK_END
             ? program.root
             : NULL;
}

#include "file_groups.h"
#include "host.h"
#include "threads.h"
#include "frames.h"

/* Write the classes of one file. */
#include "global_names.h"

static void java_translate(Java *j) {
  unicode_input(j);
  explicit_types(j);
  inner_annotations(j);
  Source *translated = j->l.source;
  if (j->frontend->mark_source && translated->length >= (1u << 20)) {
    size_t words = (translated->length - 1) / 32 + 1;
    uint32_t *marks = source_alloc(translated->arena, words * sizeof *marks);
    j->frontend->mark_source(translated->text, translated->length, java_marks, marks);
    j->source_marks = marks;
  }
  next(j);
  inspect_selectors(j);
  if (!j->prints) {
    j->prints = 1;
    write_word(j, "import { print as $println } from \"ziran\";");
  }
  if (take(j, "package")) {
    path(j, 0);
  }
  module_graph(j);
  while (take(j, "import")) {
    path(j, 1);
  }
  written_names(j);
  wildcard_types(j);
  qualified_imports(j);
  scan_units(j);
  if (j->l.token.kind == TOK_END) {
    error(j, "expected class or interface");
  }
  while (j->l.token.kind != TOK_END) {
    modifiers(j);
    if (take(j, ";")) {
      continue;
    }
    class_declaration(j, NULL, 0, NULL, 0);
  }
  start_late_fields(j);
}

static Node *java_parse(Frontend *frontend, Source *source, const char **files,
                        size_t count, int entry) {
  (void)files, (void)count, (void)entry;
  Source *normalized = source_alloc(source->arena, sizeof *normalized);
  normalized->arena = source->arena;
  /* Only the normalized text, literal output and source positions outlive
   * translation. Release lexer strings, name tables, Unicode offsets and
   * superseded output buffers before constructing the shared syntax tree.
   * A caller catching a nonlocal exit owns all allocations across that exit. */
  Arena scratch = {0};
  Source input = *source;
  Arena *parent = source->arena;
  if (!parent->trial && !parent->module_syntax && !parent->script_syntax &&
      !parent->diagnostics) {
    input.arena = &scratch;
  }
  Java j = {.l = {.source = input.arena == &scratch ? &input : source,
                  .rules = &java_lexer_rules},
            .frontend = frontend,
            .original = source,
            .normalized = normalized,
            .libraries = &(Libraries){0},
            .spelled = &(Spellings){0}};
  JavaFile *file = java_file(&j, source->path);
  if (file && file->size > 1) {
    j.group = file->leader;
    if (file == j.group) {
      compile_group(&j, parent);
    } else {
      pass_on(&j, file);
    }
  } else {
    java_translate(&j);
  }
  if (j.entry && !j.group && !frontend->modules->next) {
    Lexer tokens = {.source = j.l.source, .rules = &java_lexer_rules};
    lex_next(&tokens);
    Node *program = print_entry(&j, tokens);
    if (program) {
      source_finish_diagnostics(&scratch);
      source_free(&scratch);
      return program;
    }
  }
  if (j.other_main && !j.entry && !j.view && !j.group) {
    error(&j, "expected a static void main(String[] args)");
  }
  if (j.entry) {
    write_word(&j, format(&j, "export function main() { %s }", run_main(&j, j.entry)));
  }
  if (j.view) {
    /* A static zx_view() makes the program a window, as in C. */
    write_word(
        &j, format(&j, "export function zx_view() { return %s.zx_view(); }", j.view));
  }
  /* Class.isInstance needs the Android implementation even when a class
   * literal is the only use. Register its dependencies before emitting helpers. */
  for (Name *literal = j.literals; literal; literal = literal->next) {
    android_type_test(&j, literal->name);
  }
  if (!j.group) {
    describe_classes(&j);
    package_imports(&j);
    library_imports(&j);
  }
  xml_prepare(&j);
  if (j.logging) {
    j.calendar |= 3;
    logging_levels(&j);
    wrap(&j, 0, logging_support, "");
  }
  if (j.scan) {
    j.java_text = j.builders = j.pipelines = 1;
    j.streams |= STREAM_VIEWS;
  }
  if (j.library_locales) {
    wrap(&j, 0, library_locale_support, "");
  }
  if (j.locales) {
    sdk_descriptor(&j, "java.util.Locale.ROOT");
    wrap(&j, 0, locale_support, "");
    wrap(&j, 0, locale_data, "");
  }
  emit_descriptors(&j);
  if (j.naming) {
    j.maps = j.sequences = 1;
    wrap(&j, 0, naming_support, "");
  }
  if (j.character_data) {
    wrap(&j, 0, character_support, "");
    wrap(&j, 0, character_data, "");
  }
  if (j.midi) {
    wrap(&j, 0, midi_support, "");
  }
  if (j.image_stream) {
    wrap(&j, 0, image_stream_support, "");
  }
  if (j.image_param) {
    wrap(&j, 0, image_param_support, "");
  }
  if (j.serial_rows) {
    wrap(&j, 0, serial_support, "");
  }
  if (j.rows) {
    j.sql_errors = j.throwables = 1;
    wrap(&j, 0, row_support, "");
  }
  if (j.dom_html) {
    for (Name *e = j.html_elements; e; e = e->next) {
      wrap(&j, 0, e->type, "");
    }
    wrap(&j, 0, dom_html_element, "");
  }
  if (j.dom_css) {
    wrap(&j, 0, dom_css_properties, "");
  }
  if (j.xml_dom) {
    wrap(&j, 0, xml_dom_support, "");
  }
  if (j.trees) {
    wrap(&j, 0, tree_support, "");
  }
  if (j.library_values) {
    wrap(&j, 0, library_value_support, "");
  }
  if (j.file_entries) {
    wrap(&j, 0, library_file_support, "");
  }
  if (j.stream_entries) {
    wrap(&j, 0, stream_entry_support, "");
  }
  if (j.logging) {
    j.console = 1;
    j.streams |= STREAM_VIEWS | STREAM_OCTETS;
  }
  if (j.appends) {
    wrap(&j, 0, append_support, "");
  }
  if (j.streams & STREAM_OCTETS) {
    wrap(&j, 0, octet_support, "");
  }
  if (j.printing) {
    j.builders = 1;
    j.numeric |= 7;
  }
  const Name *service = library_reads_any(&j);
  if (service) {
    use_wrappers(&j);
    wrap(&j, 0,
         j.literals ? "($gdxHooks as any).box = $boxNumber; ($gdxHooks as any).find = "
                      "(name: string): any => { try { return $findClass(name); } "
                      "catch (e) { return null; } }; "
                      "($gdxHooks as any).classOf = (v: any): any => "
                      "{ try { return $getClass(v); } catch (e) { return null; } }; "
                      "($gdxHooks as any).array = (type: any, a: any): any => "
                      "$javaArray(typeof type === 'string' ? $knownClass(type) : type, "
                      "a); "
                    : "($gdxHooks as any).box = $boxNumber; ",
         "");
    size_t folder = strrchr(service->type, '/') - service->type;
    wrap(&j, 0,
         format(&j, "import { hooks as $gdxHooks } from \"%.*s/services.c\"; ",
                (int)folder, service->type),
         "");
  }
  if (j.long_calls) {
    j.wrappers = 1;
    wrap(&j, 0, long_call_support, "");
  }
  if (j.longs || j.math_calls || j.atomics || j.long_calls || j.buffers || j.logging) {
    wrap(&j, 0, big_longs(&j) ? big_long_support : long_support, "");
  }
  if (j.elements) {
    wrap(&j, 0, element_support, "");
  }
  if (j.new_arrays) {
    wrap(&j, 0, array_support, "");
  }
  if (j.chars) {
    wrap(&j, 0, unit_support, "");
  }
  if (j.divides) {
    wrap(&j, 0, divisor_support, "");
  }
  if (j.grids) {
    wrap(&j, 0, grid_support, "");
  }
  if (j.builders || j.streams || j.logging || j.vectors) {
    wrap(&j, 0, jvm_builder_support, "");
  }
  for (Name *node = j.source_nodes; node; node = node->next) {
    wrap(&j, 0, node->type, "");
  }
  if (j.source_visitors) {
    wrap(&j, 0, java_source_references, "");
  }
  if (j.source_visitors & 4) {
    wrap(&j, 0, java_tree_scanner, "");
  }
  if (j.source_visitors & 8) {
    wrap(&j, 0, java_doctree_scanner, "");
  }
  if (j.source_visitors & 1) {
    wrap(&j, 0, java_tree_visitor, "");
  }
  if (j.source_visitors & 2) {
    wrap(&j, 0, java_doctree_visitor, "");
  }
  if (j.text_hits) {
    wrap(&j, 0, text_hit_support, "");
  }
  if (j.awt_adapters) {
    wrap(&j, 0, awt_adapter_support, "");
  }
  if (j.awt_multicast) {
    wrap(&j, 0, awt_multicast_support, "");
  }
  if (j.events || j.swing) {
    wrap(&j, 0, event_support, "");
  }
  if (j.printing) {
    class_object(&j, "javax.print.attribute.Attribute");
    wrap(&j, 0, printing_support, "");
  }
  if (j.atomics) {
    wrap(&j, 0, atomic_support, "");
  }
  if (j.styled) {
    wrap(&j, 0, styled_support, "");
  }
  if (j.swing_text) {
    wrap(&j, 0, swing_text_support, "");
  }
  if (j.swing) {
    j.awt = j.geometry = 1;
    j.numeric |= 1;
  }
  if (j.awt) {
    wrap(&j, 0, awt_support, "");
  }
  if (j.synth) {
    wrap(&j, 0, synth_support, "");
    wrap(&j, 0, synth_painter_support, "");
  }
  if (j.multi_ui) {
    j.sequences = 1;
    wrap(&j, 0, swing_multi_support, "");
  }
  if (j.swing) {
    wrap(&j, 0, swing_support, "");
  }
  if (j.images) {
    if (j.images & 2) {
      wrap(&j, 0, indexed_color_support, "");
    }
    if (j.images & 4) {
      wrap(&j, 0, component_color_support, "");
    }
    wrap(&j, 0, image_support, "");
    emit_hint_labels(&j);
  }
  if (j.rasters) {
    wrap(&j, 0, raster_support, "");
  }
  if (j.samples) {
    wrap(&j, 0, sample_support, "");
  }
  if (j.data_buffers) {
    wrap(&j, 0, data_buffer_support, "");
  }
  if (j.math_calls) {
    wrap(&j, 0, math_support, "");
  }
  if (j.amounts) {
    wrap(&j, 0, jvm_amount_support, "");
  }
  if (j.calendar) {
    const char *root = frontend->compiler_root;
    if (!root || !*root) {
      error(&j, "calendar conversions require the compiler root");
    }
    if (j.calendar & 16) {
      wrap(&j, 0, sql_date_support, "");
    }
    wrap(&j, 0, calendar_source(&j), "");
    wrap(
        &j, 0,
        format(&j,
               "import { java_epoch as $epoch, java_civil as $civil, java_month_length "
               "as $monthLength } from \"%s/src/compiler/shared/jvm/calendar.c\"; ",
               root),
        "");
  }
  if (j.geometry) {
    wrap(&j, 0, geometry_support, "");
  }
  if (j.vectors) {
    wrap(&j, 0, vector_support, "");
  }
  if (j.entry_order) {
    wrap(&j, 0, entry_order_support, "");
  }
  if (j.factories) {
    wrap(&j, 0, factory_support, "");
  }
  if (j.management) {
    wrap(&j, 0, management_support, "");
  }
  if (j.maps) {
    wrap(&j, 0, map_support, "");
  }
  if (j.priority) {
    wrap(&j, 0, priority_support, "");
  }
  if (j.sequences) {
    wrap(&j, 0, sequence_support, "");
  }
  if (j.buffers) {
    wrap(&j, 0, buffer_support, "");
  }
  if (j.arrays) {
    wrap(&j, 0, arrays_support, "");
  }
  if (j.console && frontend->compiler_root) {
    wrap(&j, 0,
         format(&j,
                "import { java_print as $print } from "
                "\"%s/src/compiler/frontends/java/console.c\"; ",
                frontend->compiler_root),
         "");
  }
  if (j.numeric) {
    const char *root = frontend->compiler_root;
    if (!root || !*root) {
      error(&j, "numeric conversions require the compiler root");
    }
    const char *names[] = {"java_f32 as $javaF32", "java_i32 as $javaI32",
                           "java_mul32 as $javaMul32"};
    for (unsigned i = 0; i < 3; i++) {
      if (j.numeric & (1u << i)) {
        wrap(&j, 0,
             format(&j,
                    "import { %s } from \"%s/src/compiler/frontends/java/numeric.c\"; ",
                    names[i], root),
             "");
      }
    }
  }
  for (Name *module = j.needed; module; module = module->next) {
    wrap(&j, 0, format(&j, "import \"%s\"; ", module->name), "");
  }
  if (j.icu_versions) {
    wrap(&j, 0, icu_version_support, "");
  }
  emit_sparse_arrays(&j);
  if (j.rs_packer) {
    wrap(&j, 0, rs_packer_objects, "");
    wrap(&j, 0, rs_packer_storage, "");
  }
  emit_rs_vectors(&j);
  emit_rs_matrices(&j);
  emit_icu_units(&j);
  if (j.segments) {
    wrap(&j, 0, segment_support, "");
  }
  emit_print_geometry(&j);
  emit_exercises(&j);
  emit_health_goals(&j);
  emit_health_units(&j);
  if (j.half) {
    wrap(&j, 0, half_values, "");
    wrap(&j, 0, half_parse, "");
    wrap(&j, 0, half_rounding, "");
    wrap(&j, 0, half_support, "");
    if (!(j.graphics & GRAPH_FLOAT)) {
      wrap(&j, 0, graphics_float_support, "");
    }
  }
  emit_graphics(&j);
  if (j.speech) {
    emit_speech(&j);
  }
  if (j.style_spans) {
    emit_style_spans(&j);
  }
  emit_rfc822(&j);
  emit_text_utils(&j);
  if (j.spans) {
    wrap(&j, 0, selection_support, "");
    wrap(&j, 0, span_mutation, "");
    wrap(&j, 0, span_support, "");
    wrap(&j, 0, format(&j, "const $allTags=%s;", class_object(&j, "Object")), "");
  }
  emit_bluetooth(&j);
  emit_view_size(&j);
  emit_sdk_enums(&j);
  emit_class_objects(&j);
  class_table(&j);
  if (j.finalization) {
    finalization_roots(&j);
  }
  if (j.services) {
    wrap(&j, 0, service_support, "");
  }
  if (j.comparators) {
    wrap(&j, 0, comparator_support, "");
  }
  if (j.functions) {
    wrap(&j, 0,
         format(&j, "%s%s", function_support,
                j.functions & 2 ? known_function_support : ""),
         "");
  }
  if (j.pipelines) {
    wrap(&j, 0, jvm_pipeline_support, "");
  }
  if (j.diagnostics) {
    wrap(&j, 0, diagnostic_support, "");
  }
  if (j.io_errors) {
    wrap(&j, 0, io_error_support, "");
  }
  if (j.util_errors) {
    wrap(&j, 0, util_error_support, "");
  }
  if (j.sql_errors) {
    wrap(&j, 0, sql_error_support, "");
  }
  if (j.xml_transform) {
    wrap(&j, 0, xml_transform_support, "");
  }
  if (j.scan) {
    wrap(&j, 0, scan_support, "");
  }
  if (j.text_format) {
    wrap(&j, 0, text_format_support, "");
  }
  if (j.xml_stax_io) {
    wrap(&j, 0, xml_stax_io_support, "");
  }
  if (j.xml_stax) {
    wrap(&j, 0, xml_stax_support, "");
  }
  if (j.xml_sax) {
    wrap(&j, 0, xml_sax_support, "");
  }
  if (j.error_members) {
    wrap(&j, 0, error_member_support, "");
  }
  if (j.error_members || j.closes) {
    wrap(&j, 0, suppressed_support, "");
  }
  if (j.detail_errors) {
    wrap(&j, 0, detail_error_support, "");
  }
  if (j.own_errors) {
    wrap(&j, 0, own_error_support, "");
  }
  if (j.catches) {
    wrap(&j, 0, caught_support, "");
  }
  if (j.error_text || j.typed_catches) {
    wrap(&j, 0, error_text_support, "");
  }
  if (j.loops) {
    wrap(&j, 0, loop_support, "");
  }
  if (j.throwables) {
    wrap(&j, 0, throwable_support, "");
  }
  if (j.system & 1) {
    wrap(&j, 0, system_support, "");
  }
  if (j.typed_catches) {
    wrap(&j, 0, catch_support, "");
    emit_error_bases(&j);
  }
  if (j.bits) {
    wrap(&j, 0, bit_set_support, "");
  }
  if (j.hex_format) {
    wrap(&j, 0, hex_format_support, "");
  }
  if (j.java_text || (j.text_utils & (TEXT_OFFSETS | TEXT_CLASSIFY))) {
    wrap(&j, 0, jvm_java_point_support, "");
  }
  if (j.java_text) {
    wrap(&j, 0, jvm_java_text_support, "");
  }
  identity_table(&j);
  if (j.objects) {
    wrap(&j, 0, objects_support, "");
  }
  if (j.copies) {
    wrap(&j, 0, copy_support, "");
  }
  if (j.objects || j.plain_texts) {
    const char *numbers = library_path(&j, "java/lang/Identity");
    if (numbers) {
      write_import(&j, "$identity, $plainText", numbers, 1);
    }
  }
  if (j.formats) {
    wrap(&j, 0, format_support, "");
  }
  if (j.comparisons) {
    wrap(&j, 0, compare_support, "");
  }
  if (j.network_values) {
    wrap(&j, 0, network_support(&j), "");
  }
  if (j.array_functions) {
    wrap(&j, 0, array_function_support, "");
  }
  if (j.kind_text) {
    wrap(&j, 0, kind_text_support, "");
  }
  if (j.boxes) {
    wrap(&j, 0, box_support, "");
  }
  if (j.boxes || j.wrappers || j.kind_text || j.builders || j.streams || j.logging ||
      j.vectors) {
    wrap(&j, 0,
         format(&j, "import {%s} from \"%s/src/compiler/frontends/java/boxes.ts\"; ",
                box_imports, frontend->compiler_root),
         "");
  }
  if (j.futures) {
    wrap(&j, 0, future_support, "");
  }
  if (j.synchronizers) {
    wrap(&j, 0, synchronizer_support, "");
  }
  emit_threads(&j);
  emit_streams(&j);
  emit_frames(&j);
  emit_host(&j);
  if (j.monitors) {
    wrap(&j, 0, jvm_monitors, "");
  }
  if (j.char_sequences) {
    wrap(&j, 0,
         "export interface $JavaSequence { length(): number; charAt(index: number): "
         "number; "
         "subSequence(start: number, end: number): $JavaCharSequence; toString(): "
         "string; } "
         "export type $JavaCharSequence = string | $JavaSequence; ",
         "");
  }
  if (j.calendar || j.network_values || j.xml_sax) {
    wrap(&j, 0,
         java_profile() == JAVA_ANDROID_SOURCE ? "const $androidLibcore=true; "
                                               : jvm_jdk_profile(),
         "");
  }
  keep_global_names(&j, j.helpers);
  source_finish_diagnostics(&scratch);
  const char *text =
      input.arena == &scratch ? source_text(parent, j.buffer, j.length) : j.buffer;
  *normalized = (Source){source->path, text, j.length, parent};
  source_free(&scratch);
  Node *root = source_parse(normalized, 0);
  java_assignments(root);
  return root;
}

static const char *const java_libraries[] = {"javascript/regexp", NULL};

const Language java_language = {.parse = java_parse,
                                .libraries = java_libraries,
                                .trace_source = 1,
                                .replace_binary_classes = 1,
                                .nonnull_primitives = 1,
                                .nan_unit_power = 1};
