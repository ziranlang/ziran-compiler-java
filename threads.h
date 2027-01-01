/* ---- Threads ----
 * java.lang.Thread and the scheduler, Turn, come as Java source in library/. What the
 * language itself has of threads asks Turn: synchronized, wait and notify, the end of
 * main and the locks and futures of this frontend. */

static const char waiting_support[] =
    "function $until(ready: () => boolean, stops: boolean): void { "
    "  const turn = $Turn.now(); "
    "  $Turn.await({ is: () => ready() || (stops && turn.interrupted) }, 0); "
    "  if (stops) $Turn.checkInterrupted(null as any); "
    "} ";

/* Whether some file of the program names Thread or the scheduler. */
static int program_threads(Java *j) {
  const char *file = library_path(j, "java/lang/Turn");
  return file && known_file(j, file);
}

/* Whether the source from START to the last token names NAME. */
static int body_names(Java *j, size_t start, const char *name) {
  const char *text = j->original->text, *end = text + j->l.token.start;
  size_t length = strlen(name);
  for (const char *at = text + start; (at = strstr(at, name)) && at < end; at++) {
    if (!name_character(at[-1]) && !name_character(at[length])) {
      return 1;
    }
  }
  return 0;
}

/* What runs main of the class OWNER, and then the threads that it has started. */
static const char *run_main(Java *j, const char *owner) {
  const char *arguments =
      j->reads_arguments ? format(j, "%s()", native_call(j, "arguments")) : "[]";
  if (!program_threads(j)) {
    return format(j, "%s.main(%s);", owner, arguments);
  }
  j->threads = 1;
  native_call(j, "exit");
  return format(
      j,
      "let error: any = null, taken = false; "
      "try { %s.main(%s); } catch (e) { error = e; taken = $Turn.handles(e); } "
      "$Turn.finish(); if (taken) $native_exit(1); "
      "if (error !== null) throw error;",
      owner, arguments);
}

/* The start of a call that enters, leaves or wakes a monitor. */
static const char *monitor_call(Java *j, const char *name) {
  if (program_threads(j)) {
    j->threads = 1;
    return format(j, "$Turn.%s(", name);
  }
  j->monitors = 1;
  return format(j, "$%s(", !strcmp(name, "wake") ? "notify" : name);
}

/* The threads of a game go on once in each frame, before it draws. */
static const char frame_support[] =
    "$Turn.follow({ next: (work: any) => { const app: any = $Gdx.app; "
    "if (app == null) return false; "
    "app.postRunnable({ run: () => work.go() }); return true; } }); "
    "($Gdx as any).$uncaught = (error: any): boolean => { "
    "if (!$Turn.handles(error)) throw error; $native_exit(1); return false; }; ";

/* Imports the scheduler for the helpers that this module uses. */
static void emit_threads(Java *j) {
  const Name *game = lookup(j->libraries->classes, "com.badlogic.gdx.Gdx");
  int plays = game && game->type && binds_library(j);
  j->threads |= (j->entry || j->view || plays) && program_threads(j);
  if (!j->threads) {
    return;
  }
  if (j->futures || j->synchronizers) {
    wrap(j, 0, waiting_support, "");
  }
  if (plays) {
    native_call(j, "exit");
    wrap(j, 0, frame_support, "");
    wrap(j, 0, format(j, "import { Gdx as $Gdx } from \"%s\"; ", game->type), "");
  }
  language_import(j, "java/lang/Turn", "$Turn");
}
